package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Represents the lift of a control's thumb into its lens: up while the thumb is held or dragged, and down once it is released.
 *
 * @param motion The springs it rises and settles on.
 */
@Stable
internal class LensLift(private val motion: LensMotion = LensMotion.Control) {

    private val lift = TimedValue(0f)
    private var risenAt: Long? = null

    /** Gets how far the thumb has lifted into its lens, from 0 to 1, past 1 while its spring swings. */
    val value: Float
        get() = lift.value

    /**
     * Lifts the thumb into its lens while [isLifted], and lets it settle back after, no sooner than [LensMotion.leastMillis] after it lifted,
     * so the shortest tap still shows its lens; a thumb lifted again before then never settles. Runs until cancelled.
     *
     * @param finger The finger on the control, which the lift is counted from.
     * @param isLifted Reads whether the thumb is held, dragged or travelling.
     */
    suspend fun follow(finger: FingerTouch, isLifted: () -> Boolean): Unit =
        snapshotFlow(isLifted).distinctUntilChanged().collectLatest { lifted -> if (lifted) rise(finger) else settle(finger) }

    private suspend fun rise(finger: FingerTouch) {
        val landed = finger.landedAt.takeIf { finger.isDown }
        risenAt = landed ?: withFrameMillis { it }
        lift.animateTo(1f, motion.rise, since = landed)
    }

    private suspend fun settle(finger: FingerTouch): Unit = coroutineScope {
        val due = (risenAt ?: return@coroutineScope) + motion.leastMillis
        val now = withFrameMillis { it }
        // A finger already lifted leaves the lens to finish rising.
        if (now < due) {
            launch { lift.animateTo(1f, motion.rise) }
            delay(due - now)
        }
        risenAt = null
        lift.animateTo(0f, motion.settle, since = maxOf(due, finger.leftAt ?: due))
    }
}

/**
 * Specifies how a lens rises and settles.
 *
 * @property rise The animation it rises on.
 * @property settle The animation it settles on.
 * @property leastMillis How long it stands at least, from the moment it starts to rise.
 */
internal class LensMotion(val rise: AnimationSpec<Float>, val settle: AnimationSpec<Float>, val leastMillis: Long) {
    companion object {
        /** Gets the lens of a switch, a slider or segments. */
        val Control: LensMotion = LensMotion(spring<Float>(dampingRatio = 0.55f, stiffness = 670f).after(24), spring<Float>(dampingRatio = 1f, stiffness = 340f).after(28), 230L)

        /** Gets the lens of a tab bar, which swings past its rest as it settles. */
        val TabBar: LensMotion = LensMotion(spring(dampingRatio = 1f, stiffness = 1200f), spring<Float>(dampingRatio = 0.35f, stiffness = 300f).after(30), 210L)
    }
}
