package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * How a lifted card and its menu share the window.
 *
 * @property gap The room between the two.
 * @property placement Where the menu stands, measured from the lifted card.
 */
internal sealed class LiftedLayout(val gap: Dp, val placement: QuvenGlassMorphPlacement) {

    /**
     * Returns the room the card is held in.
     *
     * @param stage Where it is drawn.
     * @param density The density of the stage.
     * @return The room, in pixels.
     */
    abstract fun roomFor(stage: OpeningStage, density: Density): Rect

    /**
     * Returns how much of the height of its room a card may take.
     *
     * @param room The room's height, in pixels.
     * @param density The density of the stage.
     * @return The height, in pixels.
     */
    abstract fun heightOfCard(room: Float, density: Density): Float

    /**
     * Returns the height of the room a card leaves its menu without.
     *
     * @param card The card's height, in pixels.
     * @param density The density of the stage.
     * @return The height, in pixels.
     */
    abstract fun takenBy(card: Float, density: Density): Float

    /**
     * Returns how far a card moves for its open menu.
     *
     * @param card The card's bounds.
     * @param menu The open menu's bounds.
     * @param room What the bars leave of the window.
     * @param density The density of the stage.
     * @return The distance to move the card down, negative to move it up.
     */
    abstract fun follow(card: Rect, menu: Rect, room: Rect, density: Density): Float

    /** The menu under its card, or over it: both share the height of the window. */
    data object Stacked : LiftedLayout(StackedGap, QuvenGlassMorphPlacement.belowWhereItFits(gap = StackedGap, edge = MenuEdge)) {

        override fun roomFor(stage: OpeningStage, density: Density): Rect = stage.roomOffTheSides(LiftedEdge)

        override fun heightOfCard(room: Float, density: Density): Float = room - with(density) { (gap + MenuMinimumRoom).toPx() }

        override fun takenBy(card: Float, density: Density): Float = card + with(density) { gap.toPx() }

        override fun follow(card: Rect, menu: Rect, room: Rect, density: Density): Float = liftedShift(card, menu, with(density) { gap.toPx() }, room.top, room.bottom)
    }

    /** The menu at the side of its card, their tops level: each has the whole height of the window, as on an iPhone on its side. */
    data object SideBySide : LiftedLayout(SideGap, BesideTheCard) {

        override fun roomFor(stage: OpeningStage, density: Density): Rect {
            val edge = with(density) { LiftedEdge.toPx() }
            return stage.roomOffTheSides(LiftedEdge).let { Rect(it.left, max(it.top, edge), it.right, min(it.bottom, stage.size.height - edge)) }
        }

        override fun heightOfCard(room: Float, density: Density): Float = room

        override fun takenBy(card: Float, density: Density): Float = 0f

        override fun follow(card: Rect, menu: Rect, room: Rect, density: Density): Float = 0f
    }

    companion object {
        /**
         * Returns how a card and its menu share a host.
         *
         * @param stage Where they are drawn.
         * @param density The density of the stage.
         * @return The layout.
         */
        fun of(stage: OpeningStage, density: Density): LiftedLayout =
            if (density.isLowWindow(stage.size.width.toFloat(), stage.size.height.toFloat())) SideBySide else Stacked
    }
}

// After the card where the menu fits there, and before it otherwise.
private val BesideTheCard = QuvenGlassMorphPlacement { size, anchor, space, density ->
    val apart = with(density) { SideGap.roundToPx() }
    val after = anchor.right + apart
    val left = if (after + size.width <= space.width) after else anchor.left - apart - size.width
    IntOffset(left.keptInside(size.width, space.width, 0), anchor.top.keptInside(size.height, space.height, 0))
}

private val StackedGap = 22.dp

// Read on an iPhone on its side with iOS 27.
private val SideGap = 20.dp

/** The least height a context menu keeps under its lifted card: about three rows between its edges. */
private val MenuMinimumRoom = 176.dp

/** The least room between a lifted card and the screen's sides. */
private val LiftedEdge = 20.dp
