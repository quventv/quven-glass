package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Represents how far a tab bar has folded: its tabs, which close on their start, and its accessory, which draws in and comes down beside
 * them, each on a spring of its own.
 *
 * @param folded Whether the bar stands folded when the motion begins.
 */
@Stable
internal class BarFold(folded: Boolean) {

    private val closing = TimedValue(shareOf(folded))
    private val drawing = TimedValue(shareOf(folded))
    private val falling = TimedValue(shareOf(folded))
    private val drawnIn = TimedValue(0f)

    /** Gets how far the tabs have closed into their circle, from 0 to 1. */
    val tabs: Float
        get() = closing.value

    /** Gets where the accessory stands between the two places it has. */
    val accessory: AccessoryPlace
        get() = AccessoryPlace(along = drawing.value, down = falling.value, isOver = closing.targetValue == 0f)

    /** Gets how large the bar stands, as a share of its size at rest. */
    val scale: Float
        get() = 1f - LeanShrink * drawnIn.value

    /**
     * Draws the bar in with the content that scrolls, and lets it back once that is over; runs until cancelled.
     *
     * @param leaning Reads how far the scrolling has drawn it, from 0 to 1.
     */
    suspend fun lean(leaning: () -> Float): Unit = snapshotFlow(leaning).collectLatest { share ->
        if (share > 0f) drawnIn.snapTo(share) else drawnIn.animateTo(0f, LettingGo)
    }

    /**
     * Folds the bar, or opens it again.
     *
     * @param folded Whether the bar folds.
     * @param reduceMotion Whether motion is reduced, which turns the springs into a short ease.
     */
    suspend fun turn(folded: Boolean, reduceMotion: Boolean): Unit = coroutineScope {
        val springs = if (reduceMotion) Eased else if (folded) Folding else Opening
        val share = shareOf(folded)
        launch { closing.animateTo(share, springs.tabs) }
        launch { drawing.animateTo(share, springs.along) }
        launch { falling.animateTo(share, springs.down) }
    }

    /** Opens the bar at once, ending any motion under way. */
    suspend fun open() {
        for (value in listOf(closing, drawing, falling)) value.snapTo(0f)
    }

    /**
     * Specifies the animations a bar folds on.
     *
     * @property tabs The one its tabs close or open on.
     * @property along The one its accessory draws in or widens on.
     * @property down The one its accessory falls or rises on.
     */
    private class Springs(val tabs: AnimationSpec<Float>, val along: AnimationSpec<Float>, val down: AnimationSpec<Float>)

    private companion object {
        // How much smaller a bar drawn all the way in stands.
        const val LeanShrink = 0.04f
        val LettingGo = critical(78f)
        val Folding = Springs(tabs = critical(812f), along = critical(400f), down = critical(400f).after(60))
        val Opening = Springs(tabs = critical(1050f), along = critical(450f).after(30), down = critical(680f))
        val Eased = tween<Float>(ReducedMotionFadeMillis).let { Springs(it, it, it) }

        fun shareOf(folded: Boolean): Float = if (folded) 1f else 0f

        fun critical(stiffness: Float): AnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = stiffness)
    }
}

/**
 * Represents where a bar's accessory stands between its place above the resting bar and the one beside the folded circle.
 *
 * @property along How far its start has drawn in, from 0 to 1.
 * @property down How far it has come down, from 0 to 1.
 * @property isOver Whether it passes over the tabs, as it does while the bar opens, or under them.
 */
internal class AccessoryPlace(val along: Float, val down: Float, val isOver: Boolean = false)
