package tv.quven.glass

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds when a finger on a control has its panel made ready, and the time the panel counts from. */
@OptIn(ExperimentalCoroutinesApi::class)
class OpeningTouchTest {

    private var readied = 0
    private val touch = OpeningTouch().apply { onAwaited = { readied++ } }

    @Test
    fun aFingerThatRests_hasThePanelMadeReady_onceAndUntilItIsNoLongerLikelyToBeAskedFor() = runTest {
        touch.land(backgroundScope)
        advanceTimeBy(20)
        assertFalse(touch.isAwaited)

        advanceTimeBy(20)
        assertTrue(touch.isAwaited)

        touch.lift(backgroundScope, uptimeMillis = 1_000)
        advanceTimeBy(200)
        assertTrue(touch.isAwaited)
        advanceTimeBy(200)
        assertFalse(touch.isAwaited)
        assertEquals(1, readied)
    }

    @Test
    fun aFingerThatScrollsAway_makesNothingReady() = runTest {
        touch.land(backgroundScope)
        advanceTimeBy(20)
        touch.leave()
        advanceTimeBy(500)

        assertEquals(0, readied)
        assertNull(touch.millisSinceLift(2_000_000_000L))
    }

    @Test
    fun aFingerThatLeavesTheOpenPanel_setsTheTimeOfItsClosing_andMakesNothingReady() {
        touch.release(uptimeMillis = 1_000)

        assertEquals(30f, touch.millisSinceLift(1_030_000_000L)!!, 0.01f)
        assertFalse(touch.isAwaited)
        assertEquals(0, readied)
    }

    @Test
    fun theTimeSinceTheLift_isReadOnTheClockOfTheFrames_andOnlyWhileItIsRecent() = runTest {
        assertNull(touch.millisSinceLift(1_050_000_000L))

        touch.lift(backgroundScope, uptimeMillis = 1_000)

        assertEquals(50f, touch.millisSinceLift(1_050_000_000L)!!, 0.01f)
        assertNull("a frame of before", touch.millisSinceLift(990_000_000L))
        assertNull("another press is meant by now", touch.millisSinceLift(1_400_000_000L))
    }
}
