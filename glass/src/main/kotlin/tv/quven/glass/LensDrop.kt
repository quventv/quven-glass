package tv.quven.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sign
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first

/**
 * Specifies how a lens gives as it moves: its body follows it on a loose spring, as the inside of a drop follows its skin.
 *
 * @property dampingRatio The damping of that spring.
 * @property stiffness Its stiffness.
 * @property yields How much longer or shorter the lens gets for each density-independent pixel its body is away, as a share of its length.
 */
internal class LensGive(val dampingRatio: Float, val stiffness: Float, val yields: Float) {
    companion object {
        /** Gets the give of the lens of a switch or a slider. */
        val Control: LensGive = LensGive(dampingRatio = 0.45f, stiffness = 117f, yields = 0.0041f)

        /** Gets the give of the longer lens of segments, which takes longer to come to rest. */
        val Segments: LensGive = LensGive(dampingRatio = 0.32f, stiffness = 55f, yields = 0.0028f)

        /** Gets the give of the lens of a tab bar, and of its platter. */
        val TabBar: LensGive = LensGive(dampingRatio = 0.67f, stiffness = 39.5f, yields = 0.004f)
    }
}

/**
 * Represents a lens that moves as a drop does. Its leading edge keeps to its place while its body is thrown back as it sets off and forward
 * as it stops, so it grows longer and thinner first, then shorter and taller, its area always the same.
 *
 * @param give How it gives.
 */
@Stable
internal class LensDrop(give: LensGive = LensGive.Control) {

    private val body = ThrownBody(give)

    /** Gets how many times longer than at rest the lens stands, and how many times thinner. */
    var stretch: Float by mutableFloatStateOf(1f)
        private set

    /** Gets how far its middle stands from its place, as a share of its length at rest, below 0 towards the start. */
    var shift: Float by mutableFloatStateOf(0f)
        private set

    /**
     * Moves the lens; runs until cancelled.
     *
     * @param isStiff Reads whether the body still goes with the lens, as it does until the lens stands.
     * @param place Reads where the lens has its place along its way, in density-independent pixels.
     */
    suspend fun follow(isStiff: () -> Boolean = { false }, place: () -> Float) {
        while (true) {
            val from = place()
            snapshotFlow(place).first { it != from }
            move(from, isStiff, place)
        }
    }

    private suspend fun move(from: Float, isStiff: () -> Boolean, place: () -> Float) {
        var last = withFrameNanos { it }
        body.stand(from)
        do {
            withFrameNanos { frame ->
                body.follow(place(), seconds = (frame - last) / NanosPerSecond, isStiff())
                stretch = body.stretch
                shift = body.shift
                last = frame
            }
        } while (!body.isAtRest)
    }

    private companion object {
        const val NanosPerSecond = 1e9f
    }
}

/**
 * Represents the body of a lens, which follows the lens's place on a spring of its own.
 *
 * @param give How the lens gives.
 */
internal class ThrownBody(private val give: LensGive) {

    private val friction = 2f * give.dampingRatio * sqrt(give.stiffness)
    private var place = 0f
    private var pace = 0f
    private var away = 0f
    private var speed = 0f

    // The way the lens goes, from -1 to 1.
    private var way = 0f

    /** Gets a value indicating whether the lens stands still, its body in its place. */
    val isAtRest: Boolean
        get() = abs(away) < Still && abs(speed) < StillSpeed && abs(pace) < StillSpeed

    /** Gets how many times longer than at rest the lens stands. */
    val stretch: Float
        get() = 1f - way * give.yields * away

    /** Gets how far the lens's middle stands from its place, as a share of its length at rest. */
    val shift: Float
        get() = give.yields * away / 2f

    /**
     * Stands the lens somewhere, its body where that is unless it still moves.
     *
     * @param at The place, in density-independent pixels.
     */
    fun stand(at: Float) {
        place = at
    }

    /**
     * Moves the lens on, its body after it.
     *
     * @param to The place the lens has now, in density-independent pixels.
     * @param seconds The time gone by.
     * @param isStiff Whether the body goes with the lens and is thrown about only after.
     */
    fun follow(to: Float, seconds: Float, isStiff: Boolean = false) {
        if (seconds <= 0f) return
        val wasAtRest = isAtRest
        pace = (to - place) / seconds
        if (abs(pace) > TurningSpeed) way = if (wasAtRest) sign(pace) else way + (sign(pace) - way) * (TurningRate * seconds).coerceAtMost(1f)
        if (isStiff) goAlong() else spring(seconds)
        place = to
    }

    private fun goAlong() {
        away = 0f
        speed = pace
    }

    private fun spring(seconds: Float) {
        val steps = ceil(seconds / LongestStep).toInt()
        repeat(steps) {
            val by = seconds / steps
            speed -= (give.stiffness * away + friction * (speed - pace)) * by
            away += (speed - pace) * by
        }
    }

    private companion object {
        // The longest step the spring is taken on by, in seconds.
        const val LongestStep = 0.004f
        const val Still = 0.1f
        const val StillSpeed = 1f

        // The pace from which a lens counts as under way.
        const val TurningSpeed = 20f
        const val TurningRate = 20f
    }
}
