package tv.quven.glass

import android.app.Application
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
class BarFoldTest {

    @get:Rule
    val compose = createComposeRule()

    private val fold = BarFold(folded = false)
    private var folded by mutableStateOf(false)
    private var leaning by mutableFloatStateOf(0f)

    @Before
    fun standOpen() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LaunchedEffect(folded) { fold.turn(folded, reduceMotion = false) }
            LaunchedEffect(Unit) { fold.lean { leaning } }
        }
        compose.mainClock.advanceTimeBy(Settled)
    }

    private fun turn(to: Boolean) = compose.change { folded = to }

    @Test
    fun folding_theAccessoryDrawsInBeforeItFalls_andTheTabsCloseBeforeEither() {
        turn(to = true)
        compose.mainClock.advanceTimeBy(Underway)

        val accessory = fold.accessory
        assertTrue("drawn in ${accessory.along}, fallen ${accessory.down}", accessory.along > accessory.down)
        assertTrue("closed ${fold.tabs}, drawn in ${accessory.along}", fold.tabs > accessory.along)

        compose.mainClock.advanceTimeBy(Settled)
        assertEquals(listOf(1f, 1f, 1f), listOf(fold.tabs, fold.accessory.along, fold.accessory.down))
    }

    @Test
    fun folding_theTabsCloseALittlePastTheirCircle() {
        turn(to = true)

        val most = (1..40).maxOf {
            compose.mainClock.advanceTimeByFrame()
            fold.tabs
        }

        assertEquals(1.02f, most, 0.01f)
    }

    @Test
    fun opening_theAccessoryRisesBeforeItWidens() {
        turn(to = true)
        compose.mainClock.advanceTimeBy(Settled)

        turn(to = false)
        compose.mainClock.advanceTimeBy(Underway)

        val accessory = fold.accessory
        assertTrue("drawn in ${accessory.along}, fallen ${accessory.down}", accessory.down < accessory.along)
    }

    @Test
    fun opening_thePlatterComesOutOfTheCircleLast_andTheLightOfThePressLeavesInIt() {
        assertEquals(null, fold.platter.light)
        turn(to = true)
        compose.mainClock.advanceTimeBy(Settled)

        turn(to = false)
        compose.mainClock.advanceTimeBy(Underway)

        assertTrue("open ${1f - fold.tabs}, grown ${fold.platter.grown}", fold.platter.grown < 1f - fold.tabs)
        assertEquals(0.2f, fold.platter.light!!, 0.08f)
        compose.mainClock.advanceTimeBy(Settled)
        assertEquals(1f, fold.platter.grown, 0f)
        assertEquals(null, fold.platter.light)
    }

    @Test
    fun withTheContent_theBarDrawsInAtOnce_andLetGoItComesBackWithoutAJump() {
        lean(1f)
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0.96f, fold.scale, 0.001f)

        lean(0f)
        compose.mainClock.advanceTimeBy(Underway)
        assertTrue("it stood at ${fold.scale}", fold.scale in 0.962f..0.99f)
        compose.mainClock.advanceTimeBy(Settled)
        assertEquals(1f, fold.scale, 0.001f)
    }

    private fun lean(share: Float) = compose.change { leaning = share }

    private companion object {
        const val Underway = 100L
        const val Settled = 1500L
    }
}
