package tv.quven.glass

import android.app.Application
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class TimedValueTest {
    @get:Rule
    val compose = createComposeRule()

    private val value = TimedValue(0f)
    private lateinit var scope: CoroutineScope

    @Before
    fun standStill() {
        compose.mainClock.autoAdvance = false
        compose.setContent { scope = rememberCoroutineScope() }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun move(target: Float, since: Long? = null) {
        compose.runOnUiThread { scope.launch { value.animateTo(target, tween(Duration, easing = LinearEasing), since) } }
    }

    private fun draw(frames: Int = 1) = repeat(frames) { compose.mainClock.advanceTimeByFrame() }

    @Test
    fun aMovementCountedFromAFinger_isUnderWayInTheFirstFrameThatDrawsIt() {
        val landed = compose.mainClock.currentTime - 40

        move(1f, since = landed)
        draw()

        val since = compose.mainClock.currentTime - landed
        assertEquals(since / Duration.toFloat(), value.value, OneFrame)
    }

    @Test
    fun aMovementDueAMomentAfterTheFinger_waitsForIt() {
        move(1f, since = compose.mainClock.currentTime + 2 * FrameMillis)
        draw()
        assertEquals(0f, value.value, 0f)

        draw(frames = 3)
        assertEquals(2 * OneFrame, value.value, OneFrame)
    }

    @Test
    fun aMovementOfNoFinger_startsWhereItStands_asDoesOneWhoseFingerIsLongGone() {
        move(1f)
        draw()
        assertEquals(0f, value.value, 0f)

        move(1f, since = compose.mainClock.currentTime - 2 * AnswerMillis)
        draw()
        assertEquals("no leap", 0f, value.value, 2 * OneFrame)
    }

    @Test
    fun aMovementCutShort_losesNoFrame_andEndsWhereTheNextOneDoes() {
        move(1f)
        draw(frames = 11)
        val turned = value.value

        move(0f)
        draw()

        assertEquals("on its way back already", turned * (1f - OneFrame), value.value, OneFrame / 2)
        compose.mainClock.advanceTimeBy(2L * Duration)
        assertEquals(0f, value.value, 0f)
        assertFalse(value.isRunning)
    }

    @Test
    fun aMovementAbandonedHalfway_isTakenUpLater_withoutALeap() {
        lateinit var abandoned: Job
        compose.runOnUiThread { abandoned = scope.launch { value.animateTo(1f, tween(Duration, easing = LinearEasing)) } }
        draw(frames = 11)
        compose.runOnUiThread { abandoned.cancel() }
        draw(frames = 60)
        val left = value.value

        move(0f)
        draw()

        assertEquals(left, value.value, OneFrame / 2)
    }

    private companion object {
        const val Duration = 400
        const val FrameMillis = 16L
        const val OneFrame = FrameMillis / Duration.toFloat()
    }
}
