package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class QuvenGlassSegmentedTrackTest {

    @get:Rule
    val compose = createComposeRule()

    private var held by mutableIntStateOf(0)
    private val draggedTo = mutableListOf<Int>()
    private var reduceMotion by mutableStateOf(false)
    private var backdrop by mutableStateOf<QuvenGlassBackdrop?>(null)

    @Test
    fun thePill_standsUnderTheHeldOption_andSettlesUnderANewlyHeldOne() {
        render()
        assertEquals(Inset, pill().left.value, 0.5f)

        compose.runOnIdle { held = 2 }
        compose.waitForIdle()

        assertEquals(Inset + 2 * Step, pill().left.value, 0.5f)
        assertEquals(OptionWidth, pill().width.value, 0.5f)
    }

    @Test
    fun aPress_takesThePillUnderThePressedOptionBeforeRelease_andACancelReturnsIt() {
        render()

        compose.onNodeWithTag(option(1)).performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals(Inset + Step, pill().left.value, 0.5f)
        assertEquals(0, held)

        compose.onNodeWithTag(option(1)).performTouchInput { cancel() }
        compose.waitForIdle()
        assertEquals(Inset, pill().left.value, 0.5f)
    }

    @Test
    fun aPressReleased_holdsTheOption_andLeavesThePillUnderIt() {
        render()

        compose.onNodeWithTag(option(2)).performClick()
        compose.waitForIdle()

        assertEquals(2, held)
        assertEquals(Inset + 2 * Step, pill().left.value, 0.5f)
    }

    @Test
    fun onItsWay_thePillKeepsItsSize_asTheLensOfAppleTabBarDoes_andSettlesUnderTheOption() {
        render()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { held = 2 }
        val frames = (1..20).map {
            compose.mainClock.advanceTimeByFrame()
            pill()
        }

        frames.forEach { frame ->
            assertEquals(OptionWidth, frame.width.value, 0.5f)
            assertEquals(OptionHeight, frame.height.value, 0.5f)
        }
        assertTrue("The pill did not move", frames.first().left != frames.last().left)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(Inset + 2 * Step, pill().left.value, 0.5f)
    }

    @Test
    fun whereMotionIsReduced_thePillNeverStretches_onItsWayToItsPlace() {
        reduceMotion = true
        render()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { held = 2 }
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val frame = pill()
            assertEquals(OptionWidth, frame.width.value, 0.5f)
            assertTrue(frame.left.value == Inset || frame.left.value == Inset + 2 * Step)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(Inset + 2 * Step, pill().left.value, 0.5f)
    }

    @Test
    fun whereNoneIsHeld_thePillStaysWhereItStood() {
        render()
        compose.runOnIdle { held = 1 }
        compose.waitForIdle()

        compose.runOnIdle { held = -1 }
        compose.waitForIdle()

        assertEquals(Inset + Step, pill().left.value, 0.5f)
    }

    @Test
    fun aDrag_carriesThePillUnderTheFinger_andLettingGoOverAnotherOption_holdsIt() {
        render(followsDrags = true)
        val start = centreOf(0)

        compose.onNodeWithTag(TrackTag).performTouchInput {
            down(Offset(start, center.y))
            moveTo(Offset(start + Step * 0.75f, center.y))
            moveTo(Offset(start + Step * 1.5f, center.y))
        }
        compose.waitForIdle()
        val pill = pill()
        // The whole track leans after the finger.
        assertEquals(start + Step * 1.5f * 1.0111f, (pill.left.value + pill.right.value) / 2f, 0.5f)

        compose.onNodeWithTag(TrackTag).performTouchInput {
            moveTo(Offset(centreOf(2), center.y))
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf(2), draggedTo)
        assertEquals(2, held)
        assertEquals(Inset + 2 * Step, pill().left.value, 0.5f)
    }

    @Test
    fun aDragLetGoOverTheOptionItStartedOn_isLeftToThatOption() {
        render(followsDrags = true)

        compose.onNodeWithTag(TrackTag).performTouchInput {
            down(Offset(centreOf(1), center.y))
            moveTo(Offset(centreOf(1) + 20f, center.y))
            moveTo(Offset(centreOf(1) - 5f, center.y))
            up()
        }
        compose.waitForIdle()

        assertEquals(emptyList<Int>(), draggedTo)
        assertEquals(Inset + held * Step, pill().left.value, 0.5f)
    }

    @Test
    fun withoutADragAnswer_thePillStaysUnderThePressedOption_whileAFingerMoves() {
        render()

        compose.onNodeWithTag(TrackTag).performTouchInput {
            down(Offset(centreOf(0), center.y))
            moveTo(Offset(centreOf(0) + Step * 0.4f, center.y))
        }
        compose.waitForIdle()

        assertEquals(Inset, pill().left.value, 0.5f)
        compose.onNodeWithTag(TrackTag).performTouchInput { up() }
    }

    @Test
    fun overABackdrop_theTrackStillLaysOutAndAnswersItsOptions() {
        backdrop = QuvenGlassBackdrop()
        render()

        compose.onNodeWithTag(option(1)).performClick()
        compose.waitForIdle()

        assertEquals(1, held)
        assertEquals(Inset + Step, pill().left.value, 0.5f)
    }

    @Test
    @Config(qualifiers = "xxhdpi")
    fun anOption_standsAtItsExactPlace_whereTheGapIsAFractionOfAPixel() {
        render(options = 4, gap = FractionalGap.dp)

        (0 until 4).forEach { assertEquals(Inset + it * (OptionWidth + FractionalGap), optionBounds(it).left.value, HundredthOfAPixel) }
    }

    @Test
    @Config(qualifiers = "xxhdpi")
    fun anOption_standsAtItsExactPlace_rightToLeft() {
        render(options = 4, gap = FractionalGap.dp, direction = LayoutDirection.Rtl)

        val first = optionBounds(0).right.value
        (1 until 4).forEach { assertEquals(first - it * (OptionWidth + FractionalGap), optionBounds(it).right.value, HundredthOfAPixel) }
    }

    @Test
    fun anOptionAskedFor_wearsTheHeldLookAtOnce_atTheTopOfATabletsWindow_andOnAPhoneOnlyUnderItsLens() {
        var feel by mutableStateOf(QuvenGlassTrackFeel.TopTabBar)
        render(feel = { feel })
        fun dressed() = (0..2).filter { compose.onNodeWithTag(option(it)).fetchSemanticsNode().config[SemanticsProperties.Selected] }

        compose.onNodeWithTag(option(2)).performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals(listOf(2), dressed())

        compose.onNodeWithTag(option(2)).performTouchInput { cancel() }
        compose.waitForIdle()
        assertEquals(listOf(0), dressed())

        compose.runOnIdle { feel = QuvenGlassTrackFeel.TabBar }
        compose.onNodeWithTag(option(2)).performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals("the lens shows it, over the row", emptyList<Int>(), dressed())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun magnifiedOptions_growEachAboutItsOwnMiddle() {
        // A line two pixels wide down the middle of each option.
        val line = Modifier.drawBehind { drawRect(Color.White, Offset(center.x - 1f, 0f), Size(2f, size.height)) }
        val rooms = OptionRooms(List(3) { OptionWidth.dp }, OptionHeight.dp, Gap.dp)
        compose.setGlassContent {
            val growth = TrackGrowth(DpSize(rooms.span, rooms.height)) { 1f }
            OptionRow(List(3) { it }, rooms, Modifier.testTag(TrackTag), growth, held = { false }, { _, _ -> Box(Modifier.fillMaxSize().then(line)) }, magnification = { 1.5f })
        }

        listOf(0, 1, 2).forEach { index ->
            val middle = (index * Step + OptionWidth / 2f).toInt()
            val lit = (middle - 8..middle + 8).filter { compose.colourAt(TrackTag, it, (OptionHeight / 2f).toInt()).luminance() > 0.2f }
            assertEquals("option $index", middle - 2..middle + 1, lit.first()..lit.last())
        }
    }

    private fun render(
        followsDrags: Boolean = false,
        options: Int = 3,
        gap: Dp = Gap.dp,
        direction: LayoutDirection = LayoutDirection.Ltr,
        feel: () -> QuvenGlassTrackFeel = { QuvenGlassTrackFeel.TabBar },
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.size(400.dp)) {
                    val current = backdrop
                    if (current != null) Box(Modifier.fillMaxSize().quvenGlassSource(current))
                    QuvenGlassSegmentedTrack(
                        options = List(options) { it },
                        held = held,
                        optionSize = DpSize(OptionWidth.dp, OptionHeight.dp),
                        modifier = Modifier.testTag(TrackTag),
                        gap = gap,
                        inset = Inset.dp,
                        pillTag = PillTag,
                        backdrop = current,
                        reduceMotion = reduceMotion,
                        onDraggedTo = if (followsDrags) { option -> draggedTo += option; held = option } else null,
                        feel = feel(),
                    ) { index, isHeld ->
                        Box(Modifier.fillMaxSize().testTag(option(index)).semantics { selected = isHeld }.clickable { held = index })
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun pill(): DpRect = compose.onNodeWithTag(PillTag).getUnclippedBoundsInRoot()

    private fun optionBounds(index: Int): DpRect = compose.onNodeWithTag(option(index)).getUnclippedBoundsInRoot()

    private fun centreOf(index: Int) = Inset + index * Step + OptionWidth / 2f

    private fun option(index: Int) = "option-$index"

    private companion object {
        // On a screen of three pixels to the dp.
        const val HundredthOfAPixel = 0.0034f
        const val FractionalGap = -12.8f
        const val PillTag = "pill"
        const val TrackTag = "track"
        const val OptionWidth = 60f
        const val OptionHeight = 40f
        const val Gap = 4f
        const val Inset = 3f
        const val Step = OptionWidth + Gap
    }
}
