package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34], qualifiers = "w800dp-h900dp")
class QuvenGlassControlsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aStepper_stepsEachWay_andDimsTheWayItCannotTake() {
        var count by mutableIntStateOf(0)
        compose.setContent { QuvenGlassStepper({ count-- }, { count++ }, "Less", "More", canDecrement = count > 0) }

        compose.onNodeWithContentDescription("Less").assertIsNotEnabled()
        compose.onNodeWithContentDescription("More").performClick()
        compose.runOnIdle { assertEquals(1, count) }
        compose.onNodeWithContentDescription("Less").performClick()
        compose.runOnIdle { assertEquals(0, count) }
    }

    @Test
    fun aPageControl_stepsTowardsTheSideTapped_andStopsAtTheEnds() {
        var page by mutableIntStateOf(0)
        compose.setContent { QuvenGlassPageControl(3, page, { page = it }, Modifier.testTag("dots")) }

        compose.onNodeWithTag("dots").performTouchInput { click(Offset(width * 0.9f, height / 2f)) }
        compose.runOnIdle { assertEquals(1, page) }
        compose.onNodeWithTag("dots").performTouchInput { click(Offset(width * 0.05f, height / 2f)) }
        compose.onNodeWithTag("dots").performTouchInput { click(Offset(width * 0.05f, height / 2f)) }
        compose.runOnIdle { assertEquals(0, page) }
    }

    @Test
    fun aBadge_standsAtItsContentOnlyWhereItHasWords() {
        compose.setContent { QuvenGlassBadgedBox("3") { Box(Modifier) } }

        compose.onNodeWithText("3").assertExists()
    }

    @Test
    fun aDisclosureGroup_opensAndCloses_onAPressOfItsName() {
        var open by mutableStateOf(false)
        compose.setContent {
            QuvenGlassDisclosureGroup("Advanced", open, { open = it }) { Box(Modifier.testTag("inside")) }
        }

        compose.onNodeWithTag("inside").assertDoesNotExist()
        compose.onNodeWithText("Advanced").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
        compose.onNodeWithText("Advanced").performClick()
        compose.onNodeWithTag("inside").assertExists()
    }

    @Test
    fun aMonthGrid_leadsToItsFirstDay_andEndsOnAWholeWeek() {
        val cells = monthCells(YearMonth.of(2026, 12), DayOfWeek.MONDAY)

        assertNull(cells.first())
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(0, cells.size % 7)
        assertEquals(31, cells.count { it != null })
        assertEquals("December 2026", monthTitle(YearMonth.of(2026, 12), Locale.UK))
    }

    @Test
    fun aDateIsChosen_byPressingItsDay() {
        var day by mutableStateOf(LocalDate.of(2026, 12, 30))
        compose.setContent { QuvenGlassDatePicker(day, { day = it }, "Previous", "Next", today = day, locale = Locale.UK) }

        compose.onNodeWithContentDescription("15 December 2026").performClick()

        compose.runOnIdle { assertEquals(LocalDate.of(2026, 12, 15), day) }
    }

    @Test
    fun aCalendarsColumns_areCutToWholePixels_asOnAnIphoneAndOnAnIpad() {
        val day = LocalDate.of(2026, 12, 30)
        var density by mutableStateOf(Density(3f))
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides density) {
                Box(Modifier.requiredWidth(340.dp)) { QuvenGlassDatePicker(day, {}, "Previous", "Next", today = day, locale = Locale.UK) }
            }
        }
        fun column() = compose.onNodeWithContentDescription("15 December 2026").fetchSemanticsNode().let { it.positionInRoot.x } -
            compose.onNodeWithContentDescription("14 December 2026").fetchSemanticsNode().positionInRoot.x

        assertEquals("48.33 pt at three pixels", 145f, column(), 0f)
        compose.runOnIdle { density = Density(2f) }
        assertEquals("48.5 pt at two", 97f, column(), 0f)
    }

    @Test
    fun aRowSwiped_opensPastHalfItsActions_andClosesShortOfIt() {
        assertEquals(-200f, settledSwipe(-120f, reveal = 200f), 0f)
        assertEquals(0f, settledSwipe(-80f, reveal = 200f), 0f)
        assertEquals(0f, swipedTo(-10f, 40f, reveal = 200f), 0f)
        assertEquals(-203f, swipedTo(-200.5f, -10f, reveal = 200f), 0.5f)
    }

    @Test
    fun aRowsActions_areOfferedToAccessibilityWithoutTheSwipe() {
        var deleted = false
        compose.setContent {
            QuvenGlassSwipeActions(listOf(QuvenGlassSwipeAction("Delete", Color.Red) { deleted = true }), Modifier.testTag("row")) {
                Box(Modifier.fillMaxSize())
            }
        }

        val actions = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.single { it.label == "Delete" }.action() }

        compose.runOnIdle { assertTrue(deleted) }
    }

    @Test
    fun aWheelAtRest_reportsNoChoiceTheViewerDidNotMake() {
        var choices = 0
        compose.setContent { QuvenGlassWheelPicker(listOf("a", "b", "c"), "b", { choices++ }) }
        compose.waitForIdle()

        compose.runOnIdle { assertEquals(0, choices) }
    }

    @Test
    fun aClosedRow_offersNoCapsuleToAccessibility() {
        compose.setContent {
            QuvenGlassSwipeActions(listOf(QuvenGlassSwipeAction("Delete", Color.Red) {}), Modifier.testTag("row")) {
                Box(Modifier.fillMaxSize())
            }
        }

        compose.onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun aRowSwipedTowardsItsStart_movesThatWay_whicheverSideTheStartIs() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                QuvenGlassSwipeActions(listOf(QuvenGlassSwipeAction("Delete", Color.Red) {}), Modifier.testTag("row")) {
                    Box(Modifier.fillMaxWidth().height(60.dp).testTag("page"))
                }
            }
        }

        compose.onNodeWithTag("row").performTouchInput { swipeLeft() }
        val leftToRight = compose.onNodeWithTag("page", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.x
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        val rightToLeft = compose.onNodeWithTag("page", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.x

        assertTrue(leftToRight < 0f)
        assertEquals(-leftToRight, rightToLeft, 0.5f)
    }

    @Test
    fun aRowOfAWheelPressed_becomesTheChoice() {
        var chosen by mutableStateOf("b")
        compose.setContent { QuvenGlassWheelPicker(listOf("a", "b", "c"), chosen, { chosen = it }) }

        compose.onNodeWithText("c").performClick()

        compose.runOnIdle { assertEquals("c", chosen) }
    }

    @Test
    fun aWheelHandedAValueItDoesNotOffer_choosesNothingByItself() {
        var choices = 0
        compose.setContent { QuvenGlassWheelPicker(listOf("a", "b"), "z", { choices++ }) }
        compose.waitForIdle()

        compose.runOnIdle { assertEquals(0, choices) }
    }

    @Test
    fun aScreenReader_turnsThePages() {
        var page by mutableIntStateOf(0)
        compose.setContent { QuvenGlassPageControl(3, page, { page = it }, Modifier.testTag("dots")) }

        compose.onNodeWithTag("dots").performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }

        compose.runOnIdle { assertEquals(2, page) }
    }

    @Test
    fun aPagePulledPastTheThreshold_isReadAtOnce_andOnceAPull_whileItStaysUnderTheFinger() {
        var readings = 0
        val reading = renderPull { readings++ }

        compose.onNodeWithTag("pull").performTouchInput {
            down(topCenter)
            moveBy(Offset(0f, 300.dp.toPx()))
        }
        compose.runOnIdle { assertEquals("a pull short of the threshold asks for nothing", 0, readings) }
        compose.onNodeWithTag("pull").performTouchInput { repeat(3) { moveBy(Offset(0f, 40.dp.toPx())) } }

        compose.runOnIdle { assertEquals(1, readings) }
        val held = pulledPage()
        assertTrue("the page stays under the finger while it is read: $held", held > 181.5f)

        compose.onNodeWithTag("pull").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals("let go, it rests under its reading", 60f, pulledPage(), 1f)
        compose.runOnIdle { reading.value = false }
        compose.waitForIdle()
        assertEquals(0f, pulledPage(), 1f)
        assertEquals(1, readings)
    }

    @Test
    fun aPagePushedBackUpWhileItIsRead_stillRestsUnderItsReading_onceLetGo() {
        renderPull()

        compose.onNodeWithTag("pull").performTouchInput {
            down(topCenter)
            repeat(5) { moveBy(Offset(0f, 90.dp.toPx())) }
            repeat(5) { moveBy(Offset(0f, -90.dp.toPx())) }
            up()
        }
        compose.waitForIdle()

        assertEquals(60f, pulledPage(), 1f)
    }

    @Test
    fun aPull_movesThePageEverLess_andNeverPastItsHeight() {
        assertEquals(142f, pullDistance(240f, height = 912f), 1f)
        assertTrue(pullDistance(480f, height = 912f) < 2f * pullDistance(240f, height = 912f))
        assertTrue(pullDistance(100_000f, height = 912f) < 912f)
    }

    @Test
    fun aPull_brightensTheTopSpokeFirst_andTheOthersRoundTheWheel() {
        val levels = { distance: Float -> List(SpokeCount) { (pulledSpokeLight(distance / 181.5f, it) * 165).roundToInt() } }

        assertLevels(listOf(112, 89, 67, 44, 22, 0, 0, 0), levels(131.6f))
        assertLevels(listOf(134, 126, 118, 111, 103, 96, 88, 81), levels(157.3f))
        assertLevels(List(SpokeCount) { 140 }, levels(181.5f))
    }

    @Test
    fun theWheelOfAPulledPage_leadsWithOneSpoke_andEveryOneBehindItIsAStepFainter() {
        val lights = List(SpokeCount) { (turningSpokeLight(lead = 2.9f, spoke = it) * 165).roundToInt() }

        assertLevels(listOf(64, 74, 85, 13, 23, 33, 44, 54), lights)
    }

    @Test
    fun aWheel_turnsARowByItsPlace_andFadesItFromTheBandOn() {
        assertEquals(Math.toRadians(20.7), wheelAngle(32f, row = 32f), 1e-6)
        assertEquals(1f, wheelFade(0.0), 0f)
        assertTrue(wheelFade(wheelAngle(64f, 32f)) < wheelFade(wheelAngle(32f, 32f)))
    }

    @Test
    fun aWait_leadsWithItsStrongestSpoke_fadesHalfTheWheelBehindIt_andStepsByHalfASpoke() {
        val lights = List(SpokeCount) { spokeLight(lead = 3f, spoke = it) }

        assertEquals(listOf(37, 50, 63, 76, 24, 24, 24, 24), lights.map { (it * 100).roundToInt() })
        assertEquals(spokeLight(3f, 3), spokeLight(3.4f, 3), 0f)
        assertTrue(spokeLight(3.5f, 3) < spokeLight(3f, 3))
        assertEquals(spokeLight(0.5f, 0), spokeLight(8.5f, 0), 0.001f)
    }

    @Test
    fun anActivityIndicator_readsAsAWait() {
        compose.mainClock.autoAdvance = false
        compose.setContent { QuvenGlassActivityIndicator(Modifier.testTag("wait")) }
        compose.mainClock.advanceTimeByFrame()

        compose.onNodeWithTag("wait").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun aConfirmation_isClosedByAPressOutsideIt_andKeptByOneOnIt() {
        var dismissals = 0
        val alerts = QuvenGlassAlertHostState()
        compose.setContent {
            CompositionLocalProvider(LocalQuvenGlassAlertHost provides alerts) {
                Box(Modifier.fillMaxSize()) {
                    QuvenGlassConfirmationDialog("Remove?", listOf(QuvenGlassAlertAction("Remove", {})), { dismissals++ }, message = "Kept.")
                    QuvenGlassAlertHost(alerts, Modifier.testTag("host"))
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Kept.").performClick()
        compose.runOnIdle { assertEquals(0, dismissals) }
        compose.onNodeWithTag("host").performTouchInput { click(Offset(8f, 8f)) }

        compose.runOnIdle { assertEquals(1, dismissals) }
    }
    // A page that is read from the ask until the state returned is turned off.
    private fun renderPull(onAsk: () -> Unit = {}): MutableState<Boolean> {
        val reading = mutableStateOf(false)
        compose.setContent {
            QuvenGlassPullToRefresh(reading.value, { onAsk(); reading.value = true }, "Reading", Modifier.testTag("pull")) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Box(Modifier.fillMaxWidth().height(60.dp).testTag("page")) }
            }
        }
        return reading
    }

    private fun pulledPage(): Float = compose.onNodeWithTag("page").getUnclippedBoundsInRoot().top.value

    // Within two levels of the iPhone's own.
    private fun assertLevels(expected: List<Int>, levels: List<Int>) =
        expected.zip(levels).forEachIndexed { spoke, (wanted, level) -> assertEquals("spoke $spoke of $levels", wanted.toFloat(), level.toFloat(), 2f) }

}
