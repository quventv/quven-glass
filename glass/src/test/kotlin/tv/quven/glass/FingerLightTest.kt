package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class FingerLightTest {

    @get:Rule
    val compose = createComposeRule()

    private val light = FingerLight()
    private val presses = MutableInteractionSource()

    @Test
    fun aKeysPress_lightsWhereItIsSaidToFall_andDiesAwayOnceItEnds() {
        follow()
        val press = PressInteraction.Press(Offset(20f, 10f))

        send(press)

        assertEquals(TouchLight(Offset(25f, 10f), 59f, Glass.shineOn(DpSize(44.dp, 44.dp))), seenFrom(Offset(5f, 0f)))

        send(PressInteraction.Release(press))

        assertSame(TouchLight.None, seenFrom(Offset.Zero))
    }

    @Test
    fun aFinger_carriesTheLight_whateverItsPressSaysLater() {
        follow()

        compose.runOnIdle { light.gather(Offset(4f, 4f)) }
        send(PressInteraction.Press(Offset(20f, 10f)))
        compose.runOnIdle { light.gather(Offset(8f, 4f)) }
        compose.waitForIdle()

        assertEquals(Offset(8f, 4f), seenFrom(Offset.Zero).at)
    }

    @Test
    fun aLightLetGo_spreadsAsItDiesAway_andDrawsInWhereItIsCaught() {
        follow()
        compose.runOnIdle { light.gather(Offset(4f, 4f)) }
        compose.waitForIdle()
        val held = seenFrom(Offset.Zero)
        compose.mainClock.autoAdvance = false

        compose.runOnUiThread { light.fade() }
        compose.mainClock.advanceTimeBy(140)

        val leaving = seenFrom(Offset.Zero)
        val left = leaving.shine.gain / held.shine.gain
        assertEquals("half gone", 0.5f, left, 0.1f)
        assertEquals(held.sigma * (1f + 4f * (1f - left)), leaving.sigma, 0.5f)

        compose.runOnUiThread { light.gather(Offset(4f, 4f)) }
        compose.mainClock.advanceTimeBy(200)

        assertEquals(held, seenFrom(Offset.Zero))
    }

    @Test
    fun aLightPutOut_isGone_longBeforeOneThatDiesAway() {
        follow()
        compose.runOnIdle { light.gather(Offset(4f, 4f)) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false

        compose.runOnUiThread { light.extinguish() }
        compose.mainClock.advanceTimeBy(100)

        assertSame(TouchLight.None, seenFrom(Offset.Zero))
    }

    @Test
    fun glassGoneWhileItWasPressed_comesBackUnlit() {
        var stands by mutableStateOf(true)
        compose.setGlassContent {
            if (stands) {
                val scope = rememberCoroutineScope()
                DisposableEffect(Unit) {
                    light.follow(scope, presses)
                    onDispose { light.stop(scope) }
                }
            }
        }
        compose.runOnIdle { light.gather(Offset.Zero) }
        compose.waitForIdle()

        compose.runOnIdle { stands = false }
        compose.runOnIdle { stands = true }
        compose.waitForIdle()

        assertSame(TouchLight.None, seenFrom(Offset.Zero))
    }

    @Test
    fun aLightThatOtherGlassTakesOver_diesAway_evenWhereTheFormerLeavesLast() {
        lateinit var former: CoroutineScope
        lateinit var latter: CoroutineScope
        compose.setGlassContent {
            former = rememberCoroutineScope()
            latter = rememberCoroutineScope()
        }
        compose.runOnIdle {
            light.follow(former, presses)
            light.gather(Offset.Zero)
        }
        compose.waitForIdle()

        compose.runOnIdle {
            light.fade()
            light.follow(latter, presses)
            light.stop(former)
            former.cancel()
        }
        compose.waitForIdle()

        assertSame(TouchLight.None, seenFrom(Offset.Zero))
    }

    @Test
    fun glassThatDrawsALightAndLeaves_takesNothingFromTheRest() {
        var arriving by mutableStateOf(false)
        compose.setGlassContent {
            val backdrop = rememberQuvenGlassBackdrop()
            val piece = Modifier.size(44.dp).liquidGlass(backdrop, Glass, CircleShape, finger = light)
            Box(Modifier.testTag(Panel).size(44.dp).lightsUnderFinger(light)) {
                Box(piece)
                if (arriving) Box(piece)
            }
        }
        compose.runOnIdle { arriving = true }
        compose.waitForIdle()
        compose.runOnIdle { arriving = false }
        compose.waitForIdle()

        compose.onNodeWithTag(Panel).performTouchInput { down(Offset(12f, 8f)) }
        compose.waitForIdle()
        assertEquals("the panel still answers", Offset(12f, 8f), seenFrom(Offset.Zero).at)

        compose.onNodeWithTag(Panel).performTouchInput { up() }
        compose.waitForIdle()
        assertSame("and its light dies away", TouchLight.None, seenFrom(Offset.Zero))
    }

    private fun seenFrom(origin: Offset): TouchLight = light.over(origin, Glass, Size(44f, 44f), Density(1f))

    private fun follow() = compose.setGlassContent { light.follow(rememberCoroutineScope(), presses) }

    private fun send(interaction: PressInteraction) {
        compose.runOnIdle { check(presses.tryEmit(interaction)) }
        compose.waitForIdle()
    }

    private companion object {
        const val Panel = "panel"
        val Glass: QuvenGlassStyle = QuvenGlassStyle.Standard.forButtons()
    }
}
