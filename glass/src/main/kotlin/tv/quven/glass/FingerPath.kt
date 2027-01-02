package tv.quven.glass

import kotlin.math.abs

/** Represents the last stretch of a finger's way along one axis, which tells where the finger is about to be. */
internal class FingerPath {

    private val times = ArrayDeque<Long>()
    private val places = ArrayDeque<Float>()

    /**
     * Adds where the finger is, and forgets what lies further back than [StretchMillis].
     *
     * @param uptimeMillis When it was there.
     * @param place Where it was, in pixels.
     */
    fun add(uptimeMillis: Long, place: Float) {
        times += uptimeMillis
        places += place
        while (times.size > 3 && uptimeMillis - times[1] >= StretchMillis) {
            times.removeFirst()
            places.removeFirst()
        }
    }

    /**
     * Returns how far the finger will have gone in a while, slowing down as it does now, and no further than where that stops it; at
     * its last speed where it does not slow down.
     *
     * @param millis The while, in milliseconds.
     * @return The distance, in pixels, in the direction it goes; 0 for a finger that has not been seen to move.
     */
    fun onward(millis: Float): Float {
        val last = times.lastIndex
        if (last < 1) return 0f
        val half = last / 2
        val late = speedBetween(half, last)
        if (half == 0) return late * millis
        val early = speedBetween(0, half)
        // Each speed is that of the middle of its stretch.
        val slowing = (early - late) / ((times[last] - times[0]) / 2f)
        val now = late - slowing * (times[last] - times[half]) / 2f
        if (now * late <= 0f) return 0f
        // What a finger still gains is not counted on.
        if (slowing * now <= 0f) return late * millis
        val moving = millis.coerceAtMost(abs(now / slowing))
        return now * moving - slowing * moving * moving / 2f
    }

    private fun speedBetween(from: Int, to: Int): Float = (places[to] - places[from]) / (times[to] - times[from]).coerceAtLeast(1)

    private companion object {
        const val StretchMillis = 33
    }
}
