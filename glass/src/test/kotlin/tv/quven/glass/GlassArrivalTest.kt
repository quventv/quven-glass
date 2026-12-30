package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassArrivalTest {

    private val drop = Rect(Offset(99f, 300f), 30f)
    private val open = Rect(20f, 434f, 270f, 580f)
    private val arrival = GlassArrival(drop, open, cornerRadius = 33f)

    @Test
    fun theGlass_leavesItsSeed_andComesToRestAsTheOpenPanel() {
        assertEquals(drop, arrival.body(0f))
        assertEquals(open, arrival.body(1f))
    }

    @Test
    fun everyMeasureOfTheGlass_keepsToTheSameShareOfItsWay() {
        val half = arrival.body(0.5f)

        assertEquals((drop.width + open.width) / 2f, half.width, 0.001f)
        assertEquals((drop.height + open.height) / 2f, half.height, 0.001f)
        assertEquals((drop.center.x + open.center.x) / 2f, half.center.x, 0.001f)
        assertEquals((drop.center.y + open.center.y) / 2f, half.center.y, 0.001f)
    }

    @Test
    fun aSpringSwingingPastRest_carriesTheGlassPastThePanel_butNeverTurnsItInsideOutAsItLeaves() {
        assertEquals(open.width * 1.02f, GlassArrival(Rect(open.center, Size.Zero), open, 33f).body(1.02f).width, 0.001f)
        assertEquals(drop, arrival.body(-0.02f))
    }

    @Test
    fun theCorners_turnFromACapsules_toThePanelsOwn() {
        assertEquals(30f, arrival.radius(0f), 0.001f)
        assertEquals(33f, arrival.radius(1f), 0.001f)
        assertEquals(33f, arrival.radius(1.02f), 0.001f)
    }
}
