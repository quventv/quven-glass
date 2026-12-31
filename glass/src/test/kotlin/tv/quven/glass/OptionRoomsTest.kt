package tv.quven.glass

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** The rooms of a track's options, all alike and, as in an iPad's tab bar, as wide as their words. */
class OptionRoomsTest {

    private val alike = OptionRooms.alike(3, DpSize(96.dp, 32.dp), gap = 2.dp)
    private val tabs = OptionRooms(listOf(78.5.dp, 73.5.dp, 80.dp, 72.5.dp), height = 36.dp, gap = 0.dp)
    private val none = OptionRooms(emptyList(), height = 32.dp, gap = 2.dp)

    @Test
    fun aPoint_findsTheOptionUnderIt_andNoneInAGapOrPastTheRow() {
        val under = listOf(0f to 0, 95.9f to 0, 97f to -1, 98f to 1, 290f to 2, 300f to -1, -1f to -1)
        under.forEach { (x, index) -> assertEquals("at $x", index, alike.at(x.dp)) }

        assertEquals(1, tabs.at(80.dp))
        assertEquals(3, tabs.at(232.1.dp))
        assertEquals(-1, none.at(10.dp))
    }

    @Test
    fun aPointLetGo_findsTheNearestOption_inAGapAndPastEitherEndToo() {
        val nearest = listOf(10f to 0, -40f to 0, 97f to 0, 98f to 1, 194f to 1, 196f to 2, 900f to 2)
        nearest.forEach { (x, index) -> assertEquals("at $x", index, alike.nearest(x.dp)) }

        assertEquals("the middle between two of different widths", 1, tabs.nearest(78.dp))
        assertEquals(-1, none.nearest(10.dp))
    }

    @Test
    fun theRow_isAsLongAsItsRoomsAndTheGapsBetweenThem() {
        assertEquals(292f, alike.span.value, 0.001f)
        assertEquals(304.5f, tabs.span.value, 0.001f)
        assertEquals(152f, tabs.startOf(2).value, 0.001f)
        assertEquals(0f, none.span.value, 0f)
    }
}
