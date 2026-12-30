package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Where a card stands once lifted.
 *
 * @property bounds Its bounds, which its menu is placed beside.
 * @property shift How far it has moved to stand whole inside the room, before its menu moves it.
 * @property fit The share of its lifted size it keeps so its menu has room, 1 where the room holds both.
 * @property gap The room between it and its menu, in pixels.
 */
internal class LiftedCard(val bounds: Rect, val shift: Offset, val fit: Float, val gap: Float) {
    companion object {
        /**
         * Lifts [preview] on [stage].
         *
         * @param preview What lifts.
         * @param control The control's bounds.
         * @param stage The stage.
         * @param lift The share of its own size a control lifting itself lifts to.
         * @param density The density of the stage.
         * @return The lifted card.
         */
        fun of(preview: GlassMenuPreview, control: Rect, stage: OpeningStage, lift: Float, density: Density): LiftedCard = with(density) {
            val gap = preview.gap.toPx()
            val full = preview.lifted(control, lift)
            // A card too tall to leave its menu room shrinks as it lifts, as the system's preview does, never the menu.
            val fit = liftedFit(full.height, stage.roomBottom - stage.roomTop, gap, MenuMinimumRoom.toPx())
            val held = full.scaledAboutCentre(fit)
            val edge = LiftedEdge.toPx()
            val shift = Offset(shiftInside(held.left, held.right, edge, stage.size.width - edge), liftedInside(held, stage.roomTop, stage.roomBottom))
            LiftedCard(held.translate(shift), shift, fit, gap)
        }
    }
}

/**
 * Draws a control's [preview] lifted out of the screen, which dims behind it, as far as [progress] has opened its menu:
 * the control grows to [lift] about its centre, or a preview of its own to its own size, and moves by [shift]. The veil of black at
 * [ScreenDim] covers it too until its menu is half open, and leaves it as the menu comes to rest, as the system's does.
 *
 * @param preview The control.
 * @param anchor The control's bounds, in the host's coordinates.
 * @param shift How far the control moves once lifted, to stand inside the screen with its menu beside it.
 * @param lift The share of its own size a control lifting itself lifts to.
 * @param fit The share of that size it keeps so its menu has room, 1 where the room holds both.
 * @param modifier Modifier applied to the layer the card is drawn on.
 * @param progress Reads how far the menu has opened, from 0 to 1, past 1 while its spring overshoots.
 */
@Composable
internal fun LiftedPreview(preview: GlassMenuPreview, anchor: Rect, shift: Offset, lift: Float, fit: Float, modifier: Modifier, progress: () -> Float) {
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val shown = progress().coerceIn(0f, 1f)
                val dim = ScreenDim * shown
                val over = dim * (1f - ((shown - CardClearsFrom) / (1f - CardClearsFrom)).coerceIn(0f, 1f))
                // The veil lies in two parts, under the card and over it, which darken the screen together as one.
                drawRect(Color.Black, alpha = 1f - (1f - dim) / (1f - over))
                val image = preview.imageSize(anchor)
                translate(anchor.center.x - image.width / 2f + shift.x * shown, anchor.center.y - image.height / 2f + shift.y * shown) {
                    scale(preview.scaleAt(progress(), preview.lift(lift), anchor) * lerp(1f, fit, shown), pivot = image.center) { drawLayer(preview.layer) }
                }
                drawRect(Color.Black, alpha = over)
            },
    )
}

/**
 * Returns how far a lifted control moves so its menu, held inside the screen, stands [gap] beyond it: down from a menu
 * above it, up from one below, as the system moves a card whose menu has no room beside it, never past the room's edges.
 *
 * @param lifted The lifted control's bounds.
 * @param menu The open menu's bounds.
 * @param gap The room between the two, in pixels.
 * @param top The top edge of the room the system bars leave, in pixels.
 * @param bottom The bottom edge of that room, in pixels.
 * @return The distance to move the control down, negative to move it up.
 */
internal fun liftedShift(lifted: Rect, menu: Rect, gap: Float, top: Float, bottom: Float): Float {
    val wanted = if (menu.center.y < lifted.center.y) (menu.bottom + gap - lifted.top).coerceAtLeast(0f)
    else (menu.top - gap - lifted.bottom).coerceAtMost(0f)
    return if (top - lifted.top <= bottom - lifted.bottom) wanted.coerceIn(top - lifted.top, bottom - lifted.bottom) else wanted
}

/**
 * Returns how far a lifted control moves to stand whole inside the room the system bars leave, as the system brings a card
 * partly scrolled under them back into view before it opens its menu; one taller than the room keeps its top in view.
 *
 * @param lifted The lifted control's bounds.
 * @param top The top edge of the room, in pixels.
 * @param bottom The bottom edge of the room, in pixels.
 * @return The distance to move the control down, negative to move it up; nothing where it stands inside already.
 */
internal fun liftedInside(lifted: Rect, top: Float, bottom: Float): Float = shiftInside(lifted.top, lifted.bottom, top, bottom)

/**
 * Returns how far an extent moves along one axis to stand inside a range, keeping its start in view where it cannot fit.
 *
 * @param start Where the extent starts.
 * @param end Where it ends.
 * @param low Where the range starts.
 * @param high Where the range ends.
 * @return The distance; nothing where it stands inside already.
 */
internal fun shiftInside(start: Float, end: Float, low: Float, high: Float): Float = when {
    start < low -> low - start
    end > high -> (high - end).coerceAtLeast(low - start)
    else -> 0f
}

/** The smallest share of its size a lifted card shrinks to for its menu. */
private const val MinimumFit = 0.35f

/**
 * Returns the share of its size a lifted card keeps so that, with the gap, its menu has at least [minimumMenu] of the
 * room: all of it where both fit, never less than [MinimumFit].
 *
 * @param height The lifted card's height.
 * @param room The room's height.
 * @param gap The gap between the card and its menu.
 * @param minimumMenu The least height the menu keeps.
 * @return The share, from [MinimumFit] to 1.
 */
internal fun liftedFit(height: Float, room: Float, gap: Float, minimumMenu: Float): Float =
    if (height <= 0f) 1f else ((room - gap - minimumMenu) / height).coerceIn(MinimumFit, 1f)

// The rectangle grown or shrunk to a share of its size about its centre.
private fun Rect.scaledAboutCentre(share: Float): Rect {
    val halfWidth = width * share / 2f
    val halfHeight = height * share / 2f
    return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
}

/** The least height a context menu keeps beside its lifted card: about three rows between its edges. */
internal val MenuMinimumRoom = 176.dp

/** The least room between a lifted card and the screen's sides. */
private val LiftedEdge = 20.dp

/** The share of its menu's opening from which a lifted card comes out from under the dimming. */
private const val CardClearsFrom = 0.5f
