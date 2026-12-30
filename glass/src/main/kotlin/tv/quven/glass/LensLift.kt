package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.withFrameMillis
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How far a control's thumb has lifted into its lens: up while the thumb is held or dragged, and back down once it is let go, as
 * Apple's switches and sliders lift theirs.
 *
 * @param motion The springs it rises and settles on.
 */
@Stable
internal class LensLift(private val motion: LensMotion = LensMotion.Control) {

    private val lift = Animatable(0f)
    private var isAsked = false
    private var liftedAt: Long? = null

    /** Gets how far the thumb has lifted into its lens, from 0 to 1, past 1 while its spring swings. */
    val value: Float
        get() = lift.value

    /**
     * Lifts the thumb into its lens when [lifted], or lets it settle back, no sooner than [LensMotion.leastMillis] after it lifted, so the
     * shortest tap still shows its lens; cancelled when [lifted] changes, which keeps a thumb that is lifted again from settling.
     *
     * @param lifted Whether the thumb is held, dragged or travelling.
     */
    suspend fun follow(lifted: Boolean) {
        if (lifted) {
            isAsked = true
            liftedAt = withFrameMillis { it }
            lift.animateTo(1f, motion.rise)
        } else if (isAsked) {
            coroutineScope {
                val now = withFrameMillis { it }
                val shown = now - (liftedAt ?: now)
                // A finger gone at once leaves the lens to finish rising by itself.
                if (shown < motion.leastMillis) {
                    launch { lift.animateTo(1f, motion.rise) }
                    delay(motion.leastMillis - shown)
                }
                isAsked = false
                liftedAt = null
                lift.animateTo(0f, motion.settle)
            }
        }
    }
}

/**
 * The springs a lens rises and settles on.
 *
 * @property rise The spring it rises on.
 * @property settle The spring it settles on.
 * @property leastMillis How long it stands at least, from the moment it starts to rise.
 */
internal class LensMotion(val rise: SpringSpec<Float>, val settle: SpringSpec<Float>, val leastMillis: Long) {
    companion object {
        /** Gets the lens of a switch, a slider or segments, read on an iPhone with iOS 27, on a switch held and on one tapped. */
        val Control: LensMotion = LensMotion(spring(dampingRatio = 0.55f, stiffness = 670f), spring(dampingRatio = 1f, stiffness = 340f), 230L)

        /** Gets the lens of a tab bar, which swings past its rest as it settles. */
        val TabBar: LensMotion = LensMotion(spring(dampingRatio = 1f, stiffness = 1200f), spring(dampingRatio = 0.35f, stiffness = 300f), 210L)
    }
}
