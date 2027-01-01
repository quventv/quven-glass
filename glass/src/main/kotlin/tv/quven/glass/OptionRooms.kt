package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * The rooms the options of a track stand in, one after another from its start.
 *
 * @property widths How wide each is.
 * @property height How tall all of them are.
 * @property gap The space between two.
 */
@Immutable
internal data class OptionRooms(val widths: List<Dp>, val height: Dp, val gap: Dp) {

    // Where each begins, and past the last where another would.
    private val starts: List<Dp> = widths.runningFold(0.dp) { start, width -> start + width + gap }

    /** Gets the number of rooms. */
    val count: Int
        get() = widths.size

    /** Gets the width of all of them together. */
    val span: Dp
        get() = if (widths.isEmpty()) 0.dp else starts.last() - gap

    /**
     * Returns where a room begins.
     *
     * @param index The option's index.
     * @return The distance from the first room's start.
     */
    fun startOf(index: Int): Dp = starts[index]

    /**
     * Returns the middle of a room.
     *
     * @param index The option's index.
     * @return The distance from the first room's start.
     */
    fun centreOf(index: Int): Dp = starts[index] + widths[index] / 2f

    /**
     * Returns the option under a point.
     *
     * @param x The point's distance from the first room's start.
     * @return The option's index, or -1 before the first, past the last and between two.
     */
    fun at(x: Dp): Int = widths.indices.firstOrNull { x >= starts[it] && x < starts[it] + widths[it] } ?: -1

    /**
     * Returns the option nearest a point, one between two or past either end included.
     *
     * @param x The point's distance from the first room's start.
     * @return The option's index, or -1 where there is none.
     */
    fun nearest(x: Dp): Int = widths.indices.minByOrNull { abs((centreOf(it) - x).value) } ?: -1

    companion object {
        /**
         * Returns rooms that are all alike.
         *
         * @param count The number of rooms.
         * @param size The size of each.
         * @param gap The space between two.
         * @return The rooms.
         */
        fun alike(count: Int, size: DpSize, gap: Dp): OptionRooms = OptionRooms(List(count) { size.width }, size.height, gap)
    }
}
