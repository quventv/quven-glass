package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * Represents the placement of a lifted card.
 *
 * @property bounds Its bounds, which its menu is placed beside.
 * @property shift How far it has moved to stand whole inside the room, before its menu moves it.
 * @property fit The share of its lifted size it keeps so its menu has room, 1 where the room holds both.
 * @property layout How it and its menu share the window.
 */
internal class LiftedCard(val bounds: Rect, val shift: Offset, val fit: Float, val layout: LiftedLayout) {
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
            val layout = LiftedLayout.of(stage, density)
            val room = layout.roomFor(stage, density)
            val full = preview.lifted(control, lift)
            // The card shrinks to leave its menu room.
            val fit = liftedFit(full.height, layout.heightOfCard(room.height, density))
            val held = full.scaledAboutCentre(fit)
            val shift = Offset(shiftInside(held.left, held.right, room.left, room.right), liftedInside(held, room.top, room.bottom))
            LiftedCard(held.translate(shift), shift, fit, layout)
        }
    }
}

/**
 * Draws a control's [preview] lifted out of the screen, which dims behind it, as far as [progress] has opened its menu:
 * the control grows to [lift] about its centre, or a preview of its own to its own size, and moves by [shift], casting the soft shadow it had
 * while it was held. For a moment on either way it lets the page through, as the system's does, and on its way back the veil of black at
 * [ScreenDim] comes over it too.
 *
 * @param preview The control.
 * @param anchor The control's bounds, in the host's coordinates.
 * @param shift How far the control moves once lifted, to stand inside the screen with its menu beside it.
 * @param lift The share of its own size a control lifting itself lifts to.
 * @param fit The share of that size it keeps so its menu has room, 1 where the room holds both.
 * @param modifier Modifier applied to the layer the card is drawn on.
 * @param veil What covers it, and what shows through it, on the way it is on.
 * @param progress Reads how far the menu has opened, from 0 to 1, past 1 while its spring overshoots.
 */
@Composable
internal fun LiftedPreview(
    preview: GlassMenuPreview,
    anchor: Rect,
    shift: Offset,
    lift: Float,
    fit: Float,
    modifier: Modifier,
    veil: LiftedVeil,
    progress: () -> Float,
) {
    val shadows = LocalGraphicsContext.current.shadowContext
    val shadow = remember(shadows) { shadows.createDropShadowPainter(HeldCardShape, HeldCardShadow) }
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val shown = progress().coerceIn(0f, 1f)
                val dim = ScreenDim * shown
                val over = dim * veil.over(shown)
                // The veil lies under the card and over it; both add up.
                drawRect(Color.Black, alpha = 1f - (1f - dim) / (1f - over))
                val image = preview.imageSize(anchor)
                translate(anchor.center.x - image.width / 2f + shift.x * shown, anchor.center.y - image.height / 2f + shift.y * shown) {
                    scale(preview.scaleAt(progress(), preview.lift(lift), anchor) * lerp(1f, fit, shown), pivot = image.center) {
                        with(shadow) { draw(image, alpha = veil.shadow(shown)) }
                        drawFaded(preview.layer, veil.opacity(shown))
                    }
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
 * Returns the share of its size a lifted card keeps to stand in a height: all of it where it fits, never less than [MinimumFit].
 *
 * @param height The lifted card's height.
 * @param most The most of the room it may take.
 * @return The share, from [MinimumFit] to 1.
 */
internal fun liftedFit(height: Float, most: Float): Float =
    if (height <= 0f) 1f else (most / height).coerceIn(MinimumFit, 1f)

// The rectangle scaled about its centre.
private fun Rect.scaledAboutCentre(share: Float): Rect {
    val halfWidth = width * share / 2f
    val halfHeight = height * share / 2f
    return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
}

/** Draws a layer at an opacity of this drawing's own, which the layer keeps nothing of. */
private fun DrawScope.drawFaded(layer: GraphicsLayer, opacity: Float) {
    if (opacity >= 1f) return drawLayer(layer)
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.saveLayerAlpha(0f, 0f, layer.size.width.toFloat(), layer.size.height.toFloat(), (opacity * 255f).roundToInt())
        drawLayer(layer)
        canvas.restore()
    }
}

/** The shadow a card casts while it is held, and lifted beside its menu. */
internal val HeldCardShadow: Shadow = Shadow(radius = 30.dp, color = Color.Black, alpha = 0.28f)

/** The shape of that shadow, whatever the card's own corners. */
internal val HeldCardShape: Shape = RoundedCornerShape(16.dp)

/** The share of its shadow a card keeps beside its open menu. */
private const val LiftedShadow = 0.7f

/** Defines what covers a lifted card, and how far it is seen through, as its menu opens or closes. */
internal sealed interface LiftedVeil {

    /**
     * Returns how much of the dimming lies over the card.
     *
     * @param shown How far its menu stands open, from 0 to 1.
     * @return The share, from 0 to 1.
     */
    fun over(shown: Float): Float

    /**
     * Returns the card's opacity.
     *
     * @param shown How far its menu stands open, from 0 to 1.
     * @return The opacity, from 0 to 1.
     */
    fun opacity(shown: Float): Float

    /**
     * Returns how much of its shadow the card casts.
     *
     * @param shown How far its menu stands open, from 0 to 1.
     * @return The share, from 0 to 1.
     */
    fun shadow(shown: Float): Float

    /** The card rises over the dimming: a third of the page shows through it once its menu is a third of the way out, and none once it stands. */
    data object Rising : LiftedVeil {
        override fun over(shown: Float): Float = 0f

        override fun opacity(shown: Float): Float = 1f - 0.58f * (1f - shown) * (shown / 0.37f).coerceIn(0f, 1f)

        override fun shadow(shown: Float): Float = lerp(1f, LiftedShadow, shown)
    }

    /** The card goes back: a third of the page shows through it once a quarter of the way is done, and none at the end. */
    data object Returning : LiftedVeil {
        override fun over(shown: Float): Float = ((0.88f - shown) / 0.55f).coerceIn(0f, 1f)

        override fun opacity(shown: Float): Float {
            val done = 1f - shown
            return 1f - shown * (done / 0.2f).coerceAtMost(1f) * (0.47f - 0.22f * done)
        }

        override fun shadow(shown: Float): Float = LiftedShadow * shown
    }
}
