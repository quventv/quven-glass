package tv.quven.glass

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds the presses of a track to where a finger draws its pill. */
class GlassTrackPressesTest {

    @Test
    fun aPillThatKeepsItsGrip_staysAsFarFromTheFinger_asItsOptionWasWhenThatLanded() {
        val presses = pressesOnThree(keepsGrip = true)

        presses.press(x = 10f, uptimeMillis = 0L)
        presses.drag(x = 90f)

        assertEquals("80 on from the middle of its option", 130f, presses.dragX, 0.01f)
        assertEquals("the option under the pill", 1, presses.release(uptimeMillis = 100L))
        assertTrue(!presses.dragging)
    }

    @Test
    fun anyOtherPill_goesUnderTheFinger() {
        val presses = pressesOnThree(keepsGrip = false)

        presses.press(x = 10f, uptimeMillis = 0L)
        presses.drag(x = 90f)

        assertEquals(90f, presses.dragX, 0.01f)
        assertEquals("the option under the finger", 0, presses.release(uptimeMillis = 100L))
    }

    private fun pressesOnThree(keepsGrip: Boolean): GlassTrackPresses =
        GlassTrackPresses(keepsGrip).apply { lay(OptionRooms.alike(3, DpSize(100.dp, 40.dp), gap = 0.dp), inset = 0.dp, Density(1f)) }
}
