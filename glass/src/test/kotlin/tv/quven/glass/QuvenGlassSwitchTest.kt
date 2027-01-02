package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class QuvenGlassSwitchTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aSwitch_isAsLargeAsApples_andReadsAsASwitch() {
        render { QuvenGlassSwitch(checked = true, onCheckedChange = {}, modifier = Modifier.testTag(SwitchTag)) }

        val bounds = compose.onNodeWithTag(SwitchTag).getUnclippedBoundsInRoot()
        assertEquals(63f, (bounds.right - bounds.left).value, 0.5f)
        assertEquals(28f, (bounds.bottom - bounds.top).value, 0.5f)
        compose.onNodeWithTag(SwitchTag)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun aPassiveSwitch_offersNoActionOfItsOwn_soARowThatChangesItIsTheOneTarget() {
        var checked by mutableStateOf(false)
        render {
            Row(Modifier.toggleable(value = checked, role = Role.Switch) { checked = it }.testTag(RowTag)) {
                QuvenGlassSwitch(checked = checked, onCheckedChange = null)
            }
        }

        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onNodeWithTag(RowTag).performClick()
        compose.runOnIdle { assertTrue(checked) }
        compose.onNodeWithTag(RowTag)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun aTap_turnsTheSwitchOver() {
        var checked by mutableStateOf(false)
        render { QuvenGlassSwitch(checked = checked, onCheckedChange = { checked = it }, modifier = Modifier.testTag(SwitchTag)) }

        compose.onNodeWithTag(SwitchTag).performClick()
        compose.runOnIdle { assertTrue(checked) }
        compose.onNodeWithTag(SwitchTag).performClick()
        compose.runOnIdle { assertEquals(false, checked) }
    }

    @Test
    fun aDragAcross_turnsTheSwitchToTheSideItIsLetGoNearer_once() {
        val changes = mutableListOf<Boolean>()
        var checked by mutableStateOf(false)
        render {
            QuvenGlassSwitch(checked = checked, onCheckedChange = { changes += it; checked = it }, modifier = Modifier.testTag(SwitchTag))
        }

        dragThumb(from = 0.25f, to = 0.9f)

        compose.runOnIdle { assertEquals(listOf(true), changes) }
    }

    @Test
    fun aDragThatComesBack_leavesTheSwitchAsItWas() {
        val changes = mutableListOf<Boolean>()
        render { QuvenGlassSwitch(checked = false, onCheckedChange = { changes += it }, modifier = Modifier.testTag(SwitchTag)) }

        dragThumb(from = 0.25f, to = 0.9f, back = 0.2f)

        compose.runOnIdle { assertEquals(emptyList<Boolean>(), changes) }
    }

    @Test
    fun aDragAcross_inARightToLeftLayout_runsTheOtherWay() {
        val changes = mutableListOf<Boolean>()
        render(LayoutDirection.Rtl) {
            QuvenGlassSwitch(checked = false, onCheckedChange = { changes += it }, modifier = Modifier.testTag(SwitchTag))
        }

        dragThumb(from = 0.75f, to = 0.1f)

        compose.runOnIdle { assertEquals(listOf(true), changes) }
    }

    @Test
    fun aDisabledSwitch_ignoresTapsAndDrags() {
        val changes = mutableListOf<Boolean>()
        render {
            QuvenGlassSwitch(checked = false, onCheckedChange = { changes += it }, enabled = false, modifier = Modifier.testTag(SwitchTag))
        }

        compose.onNodeWithTag(SwitchTag).performClick()
        dragThumb(from = 0.25f, to = 0.9f)

        compose.runOnIdle { assertEquals(emptyList<Boolean>(), changes) }
    }

    @Test
    fun theThumb_liftsIntoTheLensWhileHeld_andSettlesBackOnceItRests() {
        render { switchOf(checked = false, liquid = true) }
        compose.assertLensThumbSize(Thumb)

        compose.onNodeWithTag(SwitchTag).performTouchInput { down(Offset(width * 0.25f, height / 2f)) }
        compose.mainClock.advanceTimeBy(HeldMillis)
        compose.assertLensThumbSize(Lens)

        compose.onNodeWithTag(SwitchTag).performTouchInput { cancel() }
        compose.waitForIdle()
        compose.assertLensThumbSize(Thumb)
    }

    @Test
    fun aTapTooShortToSee_stillLiftsTheThumbIntoItsLens_whichSettlesByItself() {
        var checked by mutableStateOf(false)
        render { switchOf(checked = checked, liquid = true) { checked = it } }
        compose.mainClock.autoAdvance = false

        compose.onNodeWithTag(SwitchTag).performTouchInput { down(Offset(width * 0.25f, height / 2f)) }
        compose.mainClock.advanceTimeBy(TapMillis)
        compose.onNodeWithTag(SwitchTag).performTouchInput { up() }
        compose.mainClock.advanceTimeBy(RisingMillis)

        assertTrue(checked)
        val lens = compose.onNodeWithTag(LensThumbTag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("The lens stands ${lens.right - lens.left} wide", lens.right - lens.left > Lens.width * 0.9f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertLensThumbSize(Thumb)
    }

    @Test
    fun theTrack_fadesToItsNewColour_evenWhenTheThumbCrossesAtOnce() {
        val motion = SwitchThumbMotion(checked = false)
        render { LaunchedEffect(motion) { motion.followTone() } }
        compose.mainClock.autoAdvance = false

        compose.change {
            motion.startDrag()
            motion.dragBy(1f)
        }
        compose.mainClock.advanceTimeBy(FadingMillis)

        assertTrue(motion.onShare > 0f && motion.onShare < 1f)
        compose.mainClock.advanceTimeBy(FadedMillis)
        assertEquals(1f, motion.onShare, 0f)
    }

    @Test
    fun withoutLiquidGlass_theThumbStaysAThumb() {
        render { switchOf(checked = false, liquid = false) }

        compose.onNodeWithTag(SwitchTag).performTouchInput { down(Offset(width * 0.25f, height / 2f)) }
        compose.mainClock.advanceTimeBy(HeldMillis)

        compose.assertLensThumbSize(Thumb)
    }

    @Test
    fun theLensThumb_growsAboutItsCentre_asItBlursAway_andTheLensClearsOnceItHasLifted() {
        val thumb = GlassLensThumb(Thumb, Lens)
        val density = Density(1f)

        val rest = thumb.frame(density, Offset(40f, 14f), 0f)
        val half = thumb.frame(density, Offset(40f, 14f), 0.5f)
        val lifted = thumb.frame(density, Offset(40f, 14f), 1f)

        listOf(rest, half, lifted).forEach { frame ->
            assertEquals(40f, frame.center.x, 0.001f)
            assertEquals(14f, frame.center.y, 0.001f)
        }
        assertEquals(Lens.width.value, lifted.width, 0.001f)
        assertEquals(Lens.height.value, lifted.height, 0.001f)
        assertEquals((Thumb.width.value + Lens.width.value) / 2f, half.width, 0.001f)
        assertEquals(GlassLensThumb.LensFrost, thumb.material(GlassLensThumb.FrostClearStart).thinFrost.sharp)
        assertEquals(0.dp, thumb.material(1f).thinFrost.sharp)
    }

    @Test
    fun aSettlingLens_gathersTheMoreAboutIt_theLessItHasLifted() {
        fun spreadAt(lift: Float) = GlassLensThumb.Switch.material(lift).lens.spread.value

        assertEquals(5.47f, spreadAt(1f), 0.01f)
        assertEquals("a loose spring swings past", 5.47f, spreadAt(1.1f), 0.01f)
        assertEquals(11.8f, spreadAt(0.58f), 0.1f)
        assertEquals("the thumb covers it", 0f, spreadAt(0f), 0f)
    }

    @Test
    fun everyHeldLens_foldsAsDeepAtItsRim_andASlidersAloneGathersNothing() {
        val (switch, slider) = listOf(GlassLensThumb.Switch, GlassLensThumb.Slider).map { it.glass.lens }

        assertEquals(slider.bevel, switch.bevel)
        assertEquals(5.47.dp, switch.spread)
        assertEquals(0.dp, slider.spread)
        assertEquals(0f, switch.outreach(38f), 0f)
    }

    @Composable
    private fun switchOf(checked: Boolean, liquid: Boolean, onCheckedChange: (Boolean) -> Unit = {}) = GlassSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(SwitchTag),
        enabled = true,
        onColor = SwitchOnColor,
        offColor = SwitchOffColor,
        reduceMotion = false,
        interactionSource = null,
        liquid = liquid,
    )

    private fun dragThumb(from: Float, to: Float, back: Float? = null) {
        compose.onNodeWithTag(SwitchTag).performTouchInput {
            down(Offset(width * from, height / 2f))
            moveTo(Offset(width * to, height / 2f))
            if (back != null) moveTo(Offset(width * back, height / 2f))
            up()
        }
        compose.waitForIdle()
    }

    private fun render(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setGlassContent(LocalLayoutDirection provides direction) { content() }
        compose.waitForIdle()
    }

    private companion object {
        const val SwitchTag = "switch"
        const val RowTag = "row"
        const val HeldMillis = 400L
        const val TapMillis = 32L
        const val RisingMillis = 128L
        const val FadingMillis = 64L
        const val FadedMillis = 800L
        val Thumb = DpSize(37.dp, 24.dp)
        val Lens = GlassLensThumb.Switch.lens
    }
}
