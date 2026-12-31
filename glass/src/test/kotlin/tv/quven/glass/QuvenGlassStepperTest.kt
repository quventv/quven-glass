package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/** The halves of a stepper, at rest and held. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class QuvenGlassStepperTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theHalfHeld_turnsAsDarkAsItWasLight_andTheOtherStays() {
        compose.setContent {
            Box(Modifier.testTag("page").background(Color(0xFF808080))) { QuvenGlassStepper({}, {}, "Fewer", "More") }
        }
        val resting = greyAt(Held)
        val other = greyAt(Free)
        assertEquals("both halves alike", resting, other)
        assertEquals("8% of a pale grey over 128", 136, resting)

        compose.onNodeWithContentDescription("Fewer").performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals("as much of black over it", 118, greyAt(Held))
        assertEquals(other, greyAt(Free))

        compose.onNodeWithContentDescription("Fewer").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(resting, greyAt(Held))
    }

    // On the stepper's middle line, clear of its signs.
    private fun greyAt(x: Int): Int = (compose.colourAt("page", x, 16).green * 255).roundToInt()

    private companion object {
        const val Held = 9
        const val Free = 84
    }
}
