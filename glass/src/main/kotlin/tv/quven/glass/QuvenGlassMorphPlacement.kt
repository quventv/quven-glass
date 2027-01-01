package tv.quven.glass

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Returns the place of an opened [QuvenGlassMorph], given the size its content asks for, the anchor it grows from and the space
 * it stands in, all in pixels.
 */
public fun interface QuvenGlassMorphPlacement {

    /**
     * Returns the top-start corner of the opened glass.
     *
     * @param size The opened glass's size.
     * @param anchor The bounds of the control the glass grows from.
     * @param space The size of the space the glass stands in.
     * @param density The density the placement is measured at.
     * @return The opened glass's top-start corner.
     */
    public fun place(size: IntSize, anchor: IntRect, space: IntSize, density: Density): IntOffset

    public companion object {
        /**
         * Returns the placement that hangs the opened glass from the anchor's top-right corner, as a menu opens from a
         * button in the window's top-right corner, kept at least [edge] inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun hangingFromTopRight(edge: Dp = 0.dp): QuvenGlassMorphPlacement = hangingFromTop(edge) { size, anchor -> anchor.right - size.width }

        /**
         * Returns the placement that hangs the opened glass from the anchor's top-left corner, as a menu opens from a
         * button in the window's top-left corner, kept at least [edge] inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun hangingFromTopLeft(edge: Dp = 0.dp): QuvenGlassMorphPlacement = hangingFromTop(edge) { _, anchor -> anchor.left }

        private fun hangingFromTop(edge: Dp, left: (IntSize, IntRect) -> Int): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                IntOffset(
                    left(size, anchor).keptInside(size.width, space.width, inset),
                    anchor.top.keptInside(size.height, space.height, inset),
                )
            }

        /**
         * Returns the placement that stands the opened glass over its anchor, as a system menu opens from its button:
         * aligned with the anchor's side nearer the space's edge, hanging from the anchor's top where the anchor stands in
         * the upper half of the space and the glass fits, and otherwise rising from the anchor's foot, kept at least [edge]
         * inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun overAnchor(edge: Dp = 0.dp): QuvenGlassMorphPlacement = QuvenGlassMorphPlacement { size, anchor, space, density ->
            val inset = with(density) { edge.roundToPx() }
            val left = alignedStart(size, anchor, space)
            val hangs = !opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat()) && anchor.top + size.height <= space.height - inset
            val rises = anchor.bottom - size.height >= inset
            val top = if (hangs || !rises) anchor.top else anchor.bottom - size.height
            IntOffset(left.keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
        }

        /**
         * Returns the placement that stands the opened glass above or below the anchor, [gap] away from it on the side
         * with more room, aligned with the anchor's side nearer the space's edge and kept at least [edge] inside the
         * space.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun aboveOrBelow(gap: Dp, edge: Dp): QuvenGlassMorphPlacement = beside(gap, edge, ::alignedStart)

        /**
         * Returns the placement that stands the opened glass below the anchor, [gap] away from it, wherever it fits there,
         * and above it otherwise, aligned with the anchor's side nearer the space's edge and kept at least [edge] inside
         * the space, as a context menu opens beside the card it lifts.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun belowWhereItFits(gap: Dp, edge: Dp): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                val apart = with(density) { gap.roundToPx() }
                val fitsBelow = anchor.bottom + apart + size.height + inset <= space.height
                val fitsAbove = anchor.top - apart - size.height - inset >= 0
                val below = fitsBelow || (!fitsAbove && !opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat()))
                val top = if (below) anchor.bottom + apart else anchor.top - apart - size.height
                IntOffset(alignedStart(size, anchor, space).keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
            }

        /**
         * Returns the placement that stands the opened glass above or below the anchor, [gap] away from it on the side
         * with more room, centred on it and kept at least [edge] inside the space.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun aboveOrBelowCentred(gap: Dp, edge: Dp): QuvenGlassMorphPlacement =
            beside(gap, edge) { size, anchor, _ -> (anchor.center.x - size.width / 2f).roundToInt() }

        private fun beside(gap: Dp, edge: Dp, left: (IntSize, IntRect, IntSize) -> Int): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                val apart = with(density) { gap.roundToPx() }
                val top = if (opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat())) {
                    anchor.top - apart - size.height
                } else {
                    anchor.bottom + apart
                }
                IntOffset(left(size, anchor, space).keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
            }

        /**
         * Returns the placement that stands the opened glass above the anchor, centred on it, [gap] above it and at least
         * [edge] inside the space's sides, as a menu opens from an entry of a bar at the foot of the window.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun above(gap: Dp, edge: Dp): QuvenGlassMorphPlacement = QuvenGlassMorphPlacement { size, anchor, space, density ->
            val inset = with(density) { edge.roundToPx() }
            val x = (anchor.center.x - size.width / 2f).roundToInt().keptInside(size.width, space.width, inset)
            val y = (anchor.top - with(density) { gap.roundToPx() } - size.height).coerceAtLeast(0)
            IntOffset(x, y)
        }
    }
}

/**
 * Returns whether glass placed beside an anchor stands above it: where there is more room above the anchor than below.
 *
 * @param top The anchor's top.
 * @param bottom The anchor's bottom.
 * @param height The height of the space the glass stands in.
 * @return `true` if the glass stands above the anchor; otherwise, `false`.
 */
internal fun opensAbove(top: Float, bottom: Float, height: Float): Boolean = top > height - bottom

// Aligns the glass with the anchor's side nearer the space's edge.
private fun alignedStart(size: IntSize, anchor: IntRect, space: IntSize): Int =
    if (anchor.center.x > space.width / 2) anchor.right - size.width else anchor.left

// Clamps a start so that its extent stays inside the space.
internal fun Int.keptInside(extent: Int, space: Int, inset: Int): Int = keptBetween(inset, space - inset, extent)

// Clamps a start so that its extent stays between two edges.
internal fun Int.keptBetween(first: Int, last: Int, extent: Int): Int = coerceIn(first, maxOf(first, last - extent))

// Clamps a corner so that its piece stays inside a room.
internal fun IntOffset.keptIn(room: IntRect, size: IntSize): IntOffset =
    IntOffset(x.keptBetween(room.left, room.right, size.width), y.keptBetween(room.top, room.bottom, size.height))
