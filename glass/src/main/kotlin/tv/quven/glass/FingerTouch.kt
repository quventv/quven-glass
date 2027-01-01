package tv.quven.glass

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Represents the finger on a control, with the moments it landed and left, which the control's movements are counted from. */
@Stable
internal class FingerTouch {

    /** Gets a value indicating whether the finger is on the control. */
    var isDown: Boolean by mutableStateOf(false)
        private set

    /** Gets when the finger last landed, in milliseconds on the clock of the frames, or `null` before the first. */
    var landedAt: Long? = null
        private set

    /** Gets when the finger left, in milliseconds on the clock of the frames, or `null` while it is down or where it was taken away. */
    var leftAt: Long? = null
        private set

    /** Gets when the finger landed, while it is down, or when it left, on the same clock. */
    val movedAt: Long?
        get() = if (isDown) landedAt else leftAt

    /**
     * Takes a finger that lands.
     *
     * @param uptimeMillis The time of its landing.
     */
    fun land(uptimeMillis: Long) {
        landedAt = uptimeMillis
        leftAt = null
        isDown = true
    }

    /**
     * Takes the finger that leaves.
     *
     * @param uptimeMillis The time it lifted, or `null` for a finger that went elsewhere, such as into a scroll.
     */
    fun leave(uptimeMillis: Long?) {
        leftAt = uptimeMillis
        isDown = false
    }
}

/**
 * Tells [touch] when a finger goes down on this node and when it leaves it, at once and without consuming anything: a press is
 * announced only once it is known not to begin a scroll, too late for glass that answers the finger.
 *
 * @param touch The finger's record.
 * @return The decorated modifier.
 */
internal fun Modifier.touchedBy(touch: FingerTouch): Modifier = pointerInput(touch) {
    awaitEachGesture {
        touch.land(awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).uptimeMillis)
        var liftedAt: Long? = null
        try {
            liftedAt = waitForUpOrCancellation(PointerEventPass.Initial)?.uptimeMillis
        } finally {
            touch.leave(liftedAt)
        }
    }
}

/**
 * Returns how long before a frame this moment was.
 *
 * @receiver The moment, in milliseconds on the clock of the frames.
 * @param frameNanos The time of the frame, in nanoseconds.
 * @return The time in milliseconds, or `null` where the moment is too far back for what the frame draws to answer it.
 */
internal fun Long.millisBefore(frameNanos: Long): Float? =
    ((frameNanos - this * NanosPerMilli) / NanosPerMilli.toFloat()).takeIf { it in 0f..AnswerMillis.toFloat() }

/** The time a control has to answer a finger, in milliseconds. */
internal const val AnswerMillis: Long = 300L

/** The nanoseconds of a millisecond. */
internal const val NanosPerMilli: Long = 1_000_000L
