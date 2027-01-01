package tv.quven.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The finger on a control that opens a panel.
 *
 * The panel is composed while the finger is down, and its movement is timed from the finger's lift.
 */
@Stable
internal class OpeningTouch {

    private var watch: Job? = null

    /** Gets when the finger left, in milliseconds on the clock of the frames, or `null` while it is down or where it went elsewhere. */
    var liftedAt: Long? = null
        private set

    /** Gets a value indicating whether the panel may be asked for: a finger rests on the control, or has just left it. */
    var isAwaited: Boolean by mutableStateOf(false)
        private set

    /** Gets or sets what makes the panel ready, or `null` while nothing opens from the control. */
    var onAwaited: (() -> Unit)? = null

    /**
     * Takes a finger that lands. One that goes on to scroll is gone before the panel is made ready.
     *
     * @param scope The control's scope.
     */
    fun land(scope: CoroutineScope) {
        liftedAt = null
        val ready = onAwaited ?: return
        next(scope) {
            delay(RestMillis)
            isAwaited = true
            ready()
        }
    }

    /**
     * Takes the finger that leaves the control, as a press does.
     *
     * @param scope The control's scope.
     * @param uptimeMillis When it left, on the clock of the frames.
     */
    fun lift(scope: CoroutineScope, uptimeMillis: Long) {
        liftedAt = uptimeMillis
        next(scope) {
            delay(AnswerMillis)
            isAwaited = false
        }
    }

    /**
     * Takes the finger that leaves the open panel or the screen around it, which may have closed the panel.
     *
     * @param uptimeMillis The time of the lift, on the clock of the frames.
     */
    fun release(uptimeMillis: Long) {
        liftedAt = uptimeMillis
    }

    /** Takes the finger that goes elsewhere, such as into a scroll. */
    fun leave() {
        watch?.cancel()
        liftedAt = null
        isAwaited = false
    }

    /**
     * Returns how long ago the finger left.
     *
     * @param frameNanos The time of a frame.
     * @return The time in milliseconds, or `null` where no finger asked for the panel just now, as a key or the application may.
     */
    fun millisSinceLift(frameNanos: Long): Float? = liftedAt?.millisBefore(frameNanos)

    private fun next(scope: CoroutineScope, step: suspend () -> Unit) {
        watch?.cancel()
        watch = scope.launch { step() }
    }

    private companion object {
        const val RestMillis = 32L
    }
}
