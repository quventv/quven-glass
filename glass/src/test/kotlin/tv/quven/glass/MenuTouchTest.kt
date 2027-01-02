package tv.quven.glass

import androidx.compose.foundation.ScrollState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks which row of a menu a finger holds, as the light over it follows. */
@OptIn(ExperimentalCoroutinesApi::class)
class MenuTouchTest {

    private val touch = MenuTouch(ScrollState(0))
    private val first = MenuRow {}
    private val second = MenuRow {}

    @Test
    fun aRowPressed_isHeld_untilThePressEnds() = runTest(UnconfinedTestDispatcher()) {
        val press = launch { touch.holdRow(first) }
        assertEquals(first, touch.held)
        assertTrue(touch.isTouched)

        press.cancel()
        assertNull(touch.held)
        assertFalse(touch.isTouched)
    }

    @Test
    fun aSlidingFinger_holdsTheRowItIsOver_andNoneBetweenTwo() = runTest(UnconfinedTestDispatcher()) {
        val press = launch { touch.holdRow(first) }
        touch.isScrubbing = true
        touch.scrubbed = second
        assertEquals("the row it began on is held no more", second, touch.held)

        touch.scrubbed = null
        assertNull("over a divider", touch.held)
        assertTrue("the menu is touched still", touch.isTouched)
        press.cancel()
    }

    @Test
    fun aPressThatEnds_leavesTheOneThatFollowedIt() = runTest(UnconfinedTestDispatcher()) {
        val before = launch { touch.holdRow(first) }
        val after = launch { touch.holdRow(second) }

        before.cancel()
        assertEquals(second, touch.held)
        after.cancel()
    }
}
