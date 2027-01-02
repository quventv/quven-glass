package tv.quven.glass

import android.app.Application
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class LensLiftTest {
    @get:Rule
    val compose = createComposeRule()

    private val finger = FingerTouch()
    private val tapped = LensLift()
    private val untouched = LensLift()
    private val bar = LensLift(LensMotion.TabBar)
    private val segments = LensLift(LensMotion.Segments)
    private var growsTo by mutableStateOf(0.65f)
    private var lifted by mutableStateOf(false)

    @Before
    fun standStill() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LaunchedEffect(Unit) { tapped.follow(finger) { lifted } }
            LaunchedEffect(Unit) { untouched.follow(FingerTouch()) { lifted } }
            LaunchedEffect(Unit) { bar.follow(finger) { lifted } }
            LaunchedEffect(Unit) { segments.follow(FingerTouch(), growsTo = { growsTo }) { lifted } }
        }
        draw(2)
    }

    private fun draw(frames: Int = 1) = repeat(frames) { compose.mainClock.advanceTimeByFrame() }

    private fun lift(up: Boolean) = compose.change { lifted = up }

    private fun tap(sinceMillis: Long) = compose.runOnUiThread {
        finger.land(compose.mainClock.currentTime - sinceMillis - 60)
        finger.leave(compose.mainClock.currentTime - sinceMillis)
    }

    @Test
    fun aLensThatRisesAfterATap_isOnItsWayInItsFirstFrame_countedFromTheLifting() {
        tap(sinceMillis = 40)
        lift(up = true)
        draw(2)

        assertEquals(0f, untouched.value, 0.1f)
        assertTrue("it stood at ${tapped.value}", tapped.value > untouched.value + 0.2f)
    }

    @Test
    fun aThumbsLens_swingsATenthPastItsSize_once() {
        lift(up = true)
        val rise = List(40) { draw().let { untouched.growth } }

        assertEquals(1f, rise.last(), 0.005f)
        assertEquals("$rise", 1.09f, rise.max(), 0.02f)
    }

    @Test
    fun aLensOfSegments_growsAsFarAsItIsAsked_andOnFromThere_whileItsLiftIsWhole() {
        lift(up = true)
        draw(frames = 30)
        assertEquals(listOf(1f, 0.65f), listOf(segments.value, segments.growth).map { (it * 100).roundToInt() / 100f })

        compose.change { growsTo = 1f }
        draw(frames = 3)
        assertTrue("it leapt to ${segments.growth}", segments.growth in 0.66f..0.95f)
        draw(frames = 30)
        assertEquals(1f, segments.growth, 0.01f)

        lift(up = false)
        draw(frames = 60)
        assertEquals(0f, segments.growth, 0.001f)
    }

    @Test
    fun aLensLetGoBeforeItsFirstFrame_stillSettles() {
        tap(sinceMillis = 0)
        lift(up = true)
        compose.mainClock.advanceTimeBy(1, ignoreFrameDuration = true)
        lift(up = false)
        draw(frames = 90)

        assertEquals(listOf(0f, 0f), listOf(tapped.value, bar.value))
    }

    @Test
    fun aLensCountedFromATap_settlesAsMuchSooner() {
        tap(sinceMillis = 60)
        lift(up = true)
        draw(3)
        lift(up = false)

        draw(frames = 14)

        assertTrue("one at ${tapped.value}, the other at ${untouched.value}", tapped.value < untouched.value - 0.1f)
    }

    @Test
    fun thePlatterOfATabBar_goesEvenlyUnderAnyPress_andComesBackAsTheLensSettles() {
        compose.runOnUiThread { finger.land(compose.mainClock.currentTime) }
        lift(up = true)
        assertEquals(listOf(1f, 0.72f), platterAfter(32, 32))
        compose.runOnUiThread { finger.leave(compose.mainClock.currentTime) }
        lift(up = false)
        assertEquals("a finger that leaves cuts nothing short", listOf(0.28f, 0f, 0f), platterAfter(32, 32, 112))

        assertEquals(listOf(0.16f, 0.62f, 0.98f), platterAfter(32, 64, 160))
    }

    // How much of the platter shows after each wait, in milliseconds.
    private fun platterAfter(vararg millis: Int): List<Float> = millis.map {
        compose.mainClock.advanceTimeBy(it.toLong())
        (bar.platter * 100).roundToInt() / 100f
    }
}
