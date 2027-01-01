package tv.quven.glass

import android.app.Application
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class GlassPillMotionTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun stretchingEdges_widenThePillOnItsWay_whileEdgesTogetherKeepItsWidth() {
        val stretching = GlassPillMotion()
        val together = GlassPillMotion()
        val scope = scopeOnAStillClock()
        fun moveBoth(index: Int) = compose.runOnIdle {
            scope.launch { stretching.moveTo(index, Rooms, dynamics(PillEdges.Stretching), reduceMotion = false) }
            scope.launch { together.moveTo(index, Rooms, dynamics(PillEdges.Together), reduceMotion = false) }
        }
        moveBoth(0)
        compose.mainClock.advanceTimeByFrame()

        moveBoth(2)
        val widths = (1..30).map {
            compose.mainClock.advanceTimeByFrame()
            stretching.end.value - stretching.start.value to together.end.value - together.start.value
        }

        assertTrue("The stretching pill grew only to ${widths.maxOf { it.first }}", widths.maxOf { it.first } > Width + 4f)
        widths.forEach { (_, width) -> assertEquals(Width, width, 0.01f) }
        assertEquals(2 * (Width + Gap), together.start.value, 0.5f)
    }

    @Test
    fun aMoveCutShort_thenAMoveThatNeedNotTravel_stillSettlesTheLens() {
        val motion = GlassPillMotion()
        val scope = scopeOnAStillClock()
        val moves = dynamics(PillEdges.Together)
        compose.runOnIdle { scope.launch { motion.moveTo(0, Rooms, moves, reduceMotion = false) } }
        compose.mainClock.advanceTimeByFrame()
        lateinit var cutShort: Job
        compose.runOnIdle { cutShort = scope.launch { motion.moveTo(2, Rooms, moves, reduceMotion = false) } }
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { cutShort.cancel() }
        // A drag ends over the option.
        compose.runOnIdle {
            scope.launch {
                motion.follow((2 * (Width + Gap) + Width / 2f).dp, Rooms)
                motion.moveTo(2, Rooms, moves, reduceMotion = false)
            }
        }
        compose.mainClock.advanceTimeBy(400)

        assertEquals(0f, motion.travel.value, 0.001f)
    }

    @Test
    fun theLens_staysLiftedUntilThePillHasNearlyArrived_thenSettles() {
        val motion = GlassPillMotion()
        val scope = scopeOnAStillClock()
        compose.runOnIdle { scope.launch { motion.moveTo(0, Rooms, TabBar, reduceMotion = false) } }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { scope.launch { motion.moveTo(2, Rooms, TabBar, reduceMotion = false) } }
        val target = 2 * (Width + Gap)

        val lifts = (1..60).map {
            compose.mainClock.advanceTimeByFrame()
            (motion.start.value / target) to motion.travel.value
        }

        // A tap's lens holds three fifths until the pill arrives.
        val onTheWay = lifts.filter { it.first in 0.15f..0.88f }
        assertTrue("The lens dropped before the pill had nearly arrived: $onTheWay", onTheWay.all { it.second >= 0.55f })
        assertEquals(0f, lifts.last().second, 0.001f)
    }

    @Test
    fun aPill_isNearItsOption_onlyOverTheLastOfItsWay() {
        val motion = GlassPillMotion()
        val scope = scopeOnAStillClock()
        compose.runOnIdle { scope.launch { motion.moveTo(0, Rooms, TabBar, reduceMotion = false) } }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a pill at rest stands at its option", 1f, motion.nearness, 0f)
        compose.runOnIdle { scope.launch { motion.moveTo(2, Rooms, TabBar, reduceMotion = false) } }

        val way = (1..60).map {
            compose.mainClock.advanceTimeByFrame()
            motion.nearness
        }

        assertEquals(0f, way[2], 0f)
        assertTrue("it came and went: $way", way.dropWhile { it == 0f }.zipWithNext().all { (before, after) -> after >= before - 0.01f })
        assertEquals(1f, way.last(), 0f)
    }

    @Test
    fun aPill_takesTheWidthOfTheOptionItMovesTo_andNeverStretchesForIt() {
        val motion = GlassPillMotion()
        val tabs = OptionRooms(listOf(60.dp, 100.dp), height = 36.dp, gap = 0.dp)
        val scope = scopeOnAStillClock()
        fun move(index: Int) = compose.runOnIdle { scope.launch { motion.moveTo(index, tabs, dynamics(PillEdges.Together), reduceMotion = false) } }
        move(0)
        compose.mainClock.advanceTimeByFrame()

        move(1)
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            val frame = motion.frame(tabs.height, Density(1f))
            assertEquals("as wide as it rests", frame.restWidth, frame.right - frame.left, 0.5f)
        }

        assertEquals(100f, motion.rest.value, 0.5f)
        assertEquals(60f, motion.start.value, 0.5f)
    }

    private fun scopeOnAStillClock(): CoroutineScope {
        lateinit var scope: CoroutineScope
        compose.mainClock.autoAdvance = false
        compose.setContent { scope = rememberCoroutineScope() }
        compose.mainClock.advanceTimeByFrame()
        return scope
    }

    private fun dynamics(edges: PillEdges): PillDynamics =
        PillDynamics(QuvenGlassStyle.Standard.slideDamping, QuvenGlassStyle.Standard.slideStiffness, edges, PressSprings(QuvenGlassStyle.Standard.slideSpring()))

    private companion object {
        const val Width = 80f
        const val Gap = 2f
        val Rooms = OptionRooms.alike(3, DpSize(Width.dp, 32.dp), Gap.dp)
        val TabBar = PillDynamics(0.96f, 324f, PillEdges.Together, PressSprings(QuvenGlassStyle.Standard.slideSpring()))
    }
}
