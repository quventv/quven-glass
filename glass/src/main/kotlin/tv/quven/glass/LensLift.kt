package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Represents the lift of a control's thumb into its lens: up while the thumb is held or dragged, and down once it is released, the thumb
 * giving way to the lens on a movement of its own.
 *
 * @param motion How the two move.
 */
@Stable
internal class LensLift(motion: LensMotion = LensMotion.Control) {

    private val lens = HeldLift(motion.lens)
    private val giving = HeldLift(motion.giving)
    private val growing = motion.growing?.let(::HeldLift) ?: lens

    /** Gets how far the thumb has lifted into its lens, from 0 to 1, past 1 while a loose spring swings. */
    val value: Float
        get() = lens.value

    /** Gets a value indicating whether the lens stands: from then on, its movement throws its body about. */
    val isStanding: Boolean
        get() = value >= Standing

    /** Gets how far the lens has grown to its whole size, from 0 to 1. */
    val growth: Float
        get() = growing.value

    /** Gets how much of the thumb, or of the platter a lens lifts from, shows under the lens, from 0 to 1. */
    val platter: Float
        get() = 1f - giving.value.coerceIn(0f, 1f)

    /**
     * Lifts the thumb into its lens while [isLifted], and lets it settle back after, no sooner than [LiftMotion.leastMillis] after it lifted,
     * so the shortest tap still shows its lens; a thumb lifted again before then never settles. Runs until cancelled.
     *
     * @param finger The finger on the control, which the lift is counted from.
     * @param growsTo Reads how far the lens grows, where that is apart from its lift, as a share of its whole size.
     * @param isLifted Reads whether the thumb is held, dragged or travelling.
     */
    suspend fun follow(finger: FingerTouch, growsTo: () -> Float = { 1f }, isLifted: () -> Boolean): Unit = coroutineScope {
        for (lift in setOf(lens, giving)) launch { lift.follow(finger) { if (isLifted()) 1f else 0f } }
        if (growing !== lens) launch { growing.follow(finger) { if (isLifted()) growsTo() else 0f } }
    }

    private companion object {
        const val Standing = 0.96f
    }
}

/** A share that rises while a control is held, and settles back to 0 no sooner than its [motion] asks. */
@Stable
private class HeldLift(private val motion: LiftMotion) {

    private val lift = TimedValue(0f)

    // When the rise under way began, known from its first frame.
    private var risen: CompletableDeferred<Long>? = null

    val value: Float
        get() = lift.value

    suspend fun follow(finger: FingerTouch, height: () -> Float): Unit = coroutineScope {
        var stands = false
        snapshotFlow(height).distinctUntilChanged().collectLatest { to ->
            // One that grows further under a finger has risen already.
            val began = risen.takeIf { stands } ?: CompletableDeferred<Long>()
            stands = to > 0f
            if (stands) {
                risen = began
                // A finger already lifted leaves the lens to finish rising.
                this@coroutineScope.launch { rise(finger, to, began) }
            } else {
                settle(finger)
            }
        }
    }

    private suspend fun rise(finger: FingerTouch, to: Float, began: CompletableDeferred<Long>) {
        if (finger.isDown) finger.landedAt?.let(began::complete)
        lift.animateTo(to, motion.rise, since = finger.movedAt) { began.complete(it) }
    }

    private suspend fun settle(finger: FingerTouch) {
        val due = (risen ?: return).await() + motion.leastMillis
        delay((due - withFrameMillis { it }).coerceAtLeast(0L))
        risen = null
        lift.animateTo(0f, motion.settle, since = maxOf(due, finger.leftAt ?: due))
    }
}

/**
 * Specifies how a share rises and settles.
 *
 * @property rise The animation it rises on.
 * @property settle The animation it settles on.
 * @property leastMillis How long it stands at least, from the moment it starts to rise.
 */
internal class LiftMotion(val rise: AnimationSpec<Float>, val settle: AnimationSpec<Float>, val leastMillis: Long)

/**
 * Specifies how a lens rises and settles.
 *
 * @property lens How the lens does.
 * @property giving How the thumb gives way to it, and comes back.
 * @property growing How the lens grows, or `null` where it does with its lift.
 */
internal class LensMotion(val lens: LiftMotion, val giving: LiftMotion, val growing: LiftMotion? = null) {
    companion object {
        private val OfSegments = LiftMotion(spring<Float>(dampingRatio = 1f, stiffness = 1480f).after(20), spring(dampingRatio = 1f, stiffness = 440f), leastMillis = 253L)

        /** Gets the lens of a switch or a slider. */
        val Control: LensMotion = LensMotion(
            lens = LiftMotion(spring<Float>(dampingRatio = 0.6f, stiffness = 1050f).after(18), spring(dampingRatio = 1f, stiffness = 470f), leastMillis = 260L),
            giving = LiftMotion(spring<Float>(dampingRatio = 1f, stiffness = 3100f).after(27), spring(dampingRatio = 1f, stiffness = 300f), leastMillis = 245L),
        )

        /** Gets the lens of segments, which rises after its pill sets off. */
        val Segments: LensMotion = LensMotion(
            lens = OfSegments,
            giving = LiftMotion(spring(dampingRatio = 1f, stiffness = 580f), spring(dampingRatio = 1f, stiffness = 164f), leastMillis = 212L),
            growing = OfSegments,
        )

        /** Gets the lens of a tab bar. */
        val TabBar: LensMotion = LensMotion(
            lens = LiftMotion(spring<Float>(dampingRatio = 1f, stiffness = 1200f).after(TouchAnswerMillis), spring(dampingRatio = 1f, stiffness = 484f), leastMillis = 240L),
            giving = LiftMotion(tween(durationMillis = 72, delayMillis = 44, easing = LinearEasing), spring(dampingRatio = 1f, stiffness = 484f), leastMillis = 240L),
            // The lens stands before it grows.
            growing = LiftMotion(spring<Float>(dampingRatio = 1f, stiffness = 439f).after(60), spring(dampingRatio = 1f, stiffness = 484f), leastMillis = 240L),
        )
    }
}
