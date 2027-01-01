package tv.quven.glass

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Represents the place an edit menu stands in.
 *
 * @property selection The selection's bounds, in the provider's coordinates.
 * @property origin The provider's place in the window.
 * @property window The window's size.
 * @property clear From where to where the window is clear of its bars and of the keyboard, in pixels.
 * @property sides How the capsule stands across the window.
 * @property density The density the measures are read at.
 */
internal class EditMenuPlace(
    private val selection: Rect,
    private val origin: Offset,
    private val window: IntSize,
    private val clear: ClosedFloatingPointRange<Float>,
    private val sides: EditMenuSides,
    private val density: Density,
) {
    private val gap = with(density) { MenuGap.toPx() }
    private val favour = with(density) { AboveFavour.toPx() }

    /** Gets the least room between the menu and the window's edges, in pixels. */
    val margin: Int = with(density) { MenuMargin.roundToPx() }

    /**
     * Returns where the capsule stands: on the side of the selection with more room, in the middle of the selection as far as
     * the window's sides let it.
     *
     * @param size The capsule's size.
     * @return Its top left corner, in the provider's coordinates.
     */
    fun beside(size: Size): Offset {
        val over = origin.y + selection.top - clear.start
        val under = clear.endInclusive - origin.y - selection.bottom
        val top = if (over >= under - favour) selection.top - gap - size.height else selection.bottom + gap
        return Offset(middleOf(size.width) - size.width / 2f - origin.x, top)
    }

    // The middle of a capsule kept inside the window.
    private fun middleOf(width: Float): Float {
        val least = margin + width / 2f
        return sides.middleFor(origin.x + selection.center.x, width, window.width.toFloat(), density).coerceIn(least, maxOf(least, window.width - least))
    }

    /**
     * Returns where the expanded menu stands: it keeps the capsule's top and end, within the window.
     *
     * @param bar The capsule's bounds.
     * @param size The menu's size.
     * @return Its top left corner, in the provider's coordinates.
     */
    fun expandedFrom(bar: Rect, size: Size): Offset {
        val highest = margin - origin.y
        return Offset((bar.right - size.width).coerceAtLeast(margin - origin.x), bar.top.coerceIn(highest, (window.height - margin - size.height - origin.y).coerceAtLeast(highest)))
    }
}

/**
 * Specifies the horizontal placement of an edit menu's capsule.
 *
 * @property room The room it keeps from the window's sides.
 * @property lead How far past the middle of the selection its own middle stands.
 * @property yields How much of what a selection asks of it past that room it still gives, from 0 to 1.
 */
internal class EditMenuSides(private val room: Dp, private val lead: Dp, private val yields: Float) {

    /**
     * Returns where the middle of a capsule stands.
     *
     * @param selection The middle of the selection, in pixels from the window's start.
     * @param width The capsule's width, in pixels.
     * @param window The window's width, in pixels.
     * @param density The density the measures are read at.
     * @return The middle, in pixels from the window's start.
     */
    fun middleFor(selection: Float, width: Float, window: Float, density: Density): Float = with(density) {
        val wanted = selection + lead.toPx()
        val nearest = room.toPx() + width / 2f
        val held = if (nearest * 2f < window) wanted.coerceIn(nearest, window - nearest) else window / 2f
        held + (wanted - held) * yields
    }

    companion object {
        /** Gets where a phone stands the menu. */
        val Phone: EditMenuSides = EditMenuSides(room = 32.5.dp, lead = 3.dp, yields = 0.07f)

        /** Gets where a tablet stands the menu. */
        val Tablet: EditMenuSides = EditMenuSides(room = 20.dp, lead = 6.dp, yields = 0f)
    }
}

/**
 * The layout of an edit menu's capsule, as the system lays it out on a phone and on a tablet.
 *
 * @property height The capsule's height.
 * @property actionSize The size of an action's name.
 * @property actionPadding The room either side of an action's name.
 * @property hairlineHeight The height of the hairline between two actions.
 * @property hairlineColor The colour of the hairline.
 * @property endInset The room before the first action and after the last beyond their own.
 * @property maxWidth The widest the capsule stands.
 * @property sides How the capsule stands across the window.
 * @property expanded The layout of the menu its chevron expands it into.
 */
internal class EditMenuMetrics(
    val height: Dp,
    val actionSize: TextUnit,
    val actionPadding: Dp,
    val hairlineHeight: Dp,
    val hairlineColor: Color,
    val endInset: Dp,
    val maxWidth: Dp,
    val sides: EditMenuSides,
    val expanded: QuvenGlassMenuMetrics,
) {
    companion object {
        /** Gets the layout on a phone. */
        val Phone: EditMenuMetrics =
            EditMenuMetrics(44.3.dp, 15.sp, 15.5.dp, 18.3.dp, Color(0x1FFFFFFF), endInset = 4.dp, Dp.Infinity, EditMenuSides.Phone, QuvenGlassMenuMetrics.Phone)

        /** Gets the layout on a tablet: a phone's capsule of a limited width, and a menu of its own. */
        val Tablet: EditMenuMetrics = with(Phone) {
            EditMenuMetrics(height, actionSize, actionPadding, hairlineHeight, hairlineColor, endInset, 500.dp, EditMenuSides.Tablet, QuvenGlassMenuMetrics.Tablet.copy(width = 236.dp))
        }
    }
}

/**
 * Returns how many of an edit menu's actions stand in its capsule: all of them where they fit in [room],
 * otherwise as many as fit beside the chevron that expands the menu, and always the first.
 *
 * @param widths The widths of the actions, in order.
 * @param room The widest the capsule may stand.
 * @param more The width of the chevron.
 * @param hairline The width of the hairline between two actions.
 * @return The number of actions shown.
 */
internal fun editMenuFit(widths: List<Int>, room: Int, more: Int, hairline: Int): Int {
    if (widths.sum() + hairline * (widths.size - 1).coerceAtLeast(0) <= room) return widths.size
    var used = more
    var count = 0
    for (width in widths) {
        val next = used + width + if (count > 0) hairline else 0
        if (next > room && count > 0) break
        used = next
        count++
    }
    return count
}

private val MenuGap: Dp = 14.dp

// The space above the selection under which the menu turns below it.
private val AboveFavour: Dp = 20.dp

private val MenuMargin: Dp = 8.dp
