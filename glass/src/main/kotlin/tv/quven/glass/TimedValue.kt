package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

/**
 * Represents a value that moves as an animatable one does, but may be counted from a moment already past, such as a finger's landing: the
 * first frame that draws it shows it as far along as it is by then.
 *
 * A movement due a moment later waits for it, and one that cuts another short goes on from the last frame drawn, at the speed it had.
 *
 * @param initial The value it starts at.
 */
@Stable
internal class TimedValue(initial: Float) {

    private val turns = MutatorMutex()
    private var speed = AnimationVector1D(0f)
    private var drawnAt: Long? = null

    /** Gets the value at this frame. */
    var value: Float by mutableFloatStateOf(initial)
        private set

    /** Gets the value the movement under way ends at, or the value it rests at. */
    var targetValue: Float by mutableFloatStateOf(initial)
        private set

    /** Gets a value indicating whether a movement is under way. */
    var isRunning: Boolean by mutableStateOf(false)
        private set

    /**
     * Moves the value to [target], cutting short any movement under way.
     *
     * @param target The value it ends at.
     * @param spec The animation it moves on.
     * @param since When the movement begins, in milliseconds on the clock of the frames, or `null` for the first frame that draws it, as it
     * does too where that moment is too far from it to answer a finger.
     * @param onBegun Invoked with the moment the movement begins, once it is known, in milliseconds on the clock of the frames.
     */
    suspend fun animateTo(target: Float, spec: AnimationSpec<Float>, since: Long? = null, onBegun: (Long) -> Unit = {}): Unit = turns.mutate {
        val animation = TargetBasedAnimation(spec, Float.VectorConverter, value, target, speed)
        val pace = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        targetValue = target
        isRunning = true
        try {
            val began = withFrameNanos { frame ->
                beginning(frame, since).also { show(animation, frame, it, pace) }
            }
            onBegun(began / NanosPerMilli)
            while (drawnAt != null) withFrameNanos { frame -> show(animation, frame, began, pace) }
        } finally {
            isRunning = false
        }
    }

    /**
     * Takes [target] at once, ending any movement under way.
     *
     * @param target The value.
     */
    suspend fun snapTo(target: Float): Unit = turns.mutate {
        value = target
        targetValue = target
        rest()
    }

    private fun beginning(frame: Long, since: Long?): Long {
        val asked = since?.let { it * NanosPerMilli }?.takeIf { abs(frame - it) <= AnswerMillis * NanosPerMilli }
        // A movement abandoned long ago has nothing to go on from.
        val cutShort = drawnAt?.takeIf { frame - it <= LongestFrame }
        return listOfNotNull(asked, cutShort).maxOrNull() ?: frame
    }

    private fun show(animation: TargetBasedAnimation<Float, AnimationVector1D>, frame: Long, began: Long, pace: Float) {
        val played = if (pace > 0f) ((frame - began).coerceAtLeast(0L) / pace).toLong() else animation.durationNanos
        value = animation.getValueFromNanos(played)
        speed = animation.getVelocityVectorFromNanos(played)
        drawnAt = frame
        if (animation.isFinishedFromNanos(played)) rest()
    }

    private fun rest() {
        speed = AnimationVector1D(0f)
        drawnAt = null
    }

    private companion object {
        // The longest two frames of one movement stand apart, in nanoseconds.
        const val LongestFrame = 100L * NanosPerMilli
    }
}
