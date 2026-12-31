package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34], qualifiers = "w800dp-h600dp")
class QuvenGlassPopoverTest {

    @get:Rule
    val compose = createComposeRule()

    private var open by mutableStateOf(true)

    @Test
    fun aControlHighOnTheScreen_opensItsPopoverBelowIt_centredOnIt() {
        render(top = 60f)

        val control = compose.onNodeWithTag(ControlTag).getUnclippedBoundsInRoot()
        val panel = compose.onNodeWithTag(PanelTag).getUnclippedBoundsInRoot()
        assertTrue(panel.top > control.bottom)
        assertEquals(((control.left + control.right) / 2f).value, ((panel.left + panel.right) / 2f).value, 1f)
    }

    @Test
    fun aControlLowOnTheScreen_opensItsPopoverAboveIt() {
        render(top = 480f)

        val control = compose.onNodeWithTag(ControlTag).getUnclippedBoundsInRoot()
        val panel = compose.onNodeWithTag(PanelTag).getUnclippedBoundsInRoot()
        assertTrue(panel.bottom < control.top)
    }

    @Test
    fun justBelowTheMiddleOfTheWindow_thePopover_opensAboveItsControl_whateverTheBarsTake() {
        assertEquals(IntOffset(65, 440 - 13 - 111), onIphone(IntSize(280, 111), IntRect(150, 440, 260, 490)))
    }

    @Test
    fun aPopover_standsWhereItMovesLeast_asReadOnAnIphone() {
        val asked = IntSize(240, 124)
        fun button(start: Int, top: Int) = IntRect(start, top, start + 83, top + 52)

        assertEquals("centred below", IntOffset(27, 125), onIphone(asked, button(24, 60)))
        assertEquals("beside, held under the bar", IntOffset(120, 68), onIphone(asked, button(24, 90)))
        assertEquals("beside", IntOffset(150, 264), onIphone(asked, button(54, 300)))
        assertEquals("beside, over the button's end", IntOffset(153, 424), onIphone(asked, button(74, 460)))
        assertEquals("above, moved less than beside", IntOffset(27, 403), onIphone(asked, button(90, 540)))
        assertEquals("above as soon as it fits", IntOffset(121, 83), onIphone(asked, button(200, 220)))
        assertEquals("beside, before the button", IntOffset(27, 344), onIphone(asked, button(260, 380)))
        assertEquals("beside, at its place", IntOffset(37, 424), onIphone(asked, button(290, 460)))
        assertEquals("a taller panel moves less below", IntOffset(153, 155), onIphone(IntSize(240, 200), button(280, 90)))
    }

    @Test
    fun aPopover_onAWiderWindow_standsBesideAnyControlTooNearTheSideToCentreIt() {
        val placement = PointingPlacement(12.dp, top = 20f, bottom = 800f)
        fun left(start: Int, top: Int) = placement.place(IntSize(288, 126), IntRect(start, top, start + 83, top + 52), IntSize(1180, 820), Density(1f)).x

        assertEquals("beside", 24 + 83 + 13, left(24, 60))
        assertEquals("beside", 90 + 83 + 13, left(90, 540))
        assertEquals("a little off its middle", 12, left(100, 60))
        assertEquals("centred", 150 + 41 - 144, left(150, 90))
    }

    @Test
    fun aPopoverBesideItsControl_pointsAtTheSideThatFacesIt() {
        val control = Rect(24f, 90f, 100f, 141f)
        val point = checkNotNull(PointedOrigin(PointTarget(control), Density(1f)).point(Rect(113f, 68f, 353f, 192f)))

        assertEquals(PointLooks.Left.wedge, point.wedge, 0f)
        assertEquals(Rect(100f, 102.5f, 122f, 128.5f), point.bounds)
    }

    @Test
    fun aPopover_answersThePressThatOpenedIt_forAsLongAsItShows() {
        lateinit var opening: QuvenGlassMorphState
        render(top = 60f) { state ->
            opening = state
            Popover(state)
        }
        compose.runOnIdle { assertTrue(opening.isAnswered) }

        compose.runOnIdle { open = false }

        compose.runOnIdle { assertTrue(!opening.isAnswered) }
    }

    @Test
    fun aPressElsewhere_closesThePopover() {
        render(top = 60f)

        compose.onRoot().performTouchInput { click(Offset(10f, 590f)) }

        compose.runOnIdle { assertTrue(!open) }
    }

    @Test
    fun aConfirmation_standsBesideTheControlThatAsked_andAPressElsewhereClosesIt() {
        render(top = 60f) { state ->
            QuvenGlassConfirmationDialog(
                state = state,
                expanded = open,
                title = "Remove this collection?",
                actions = listOf(QuvenGlassAlertAction("Remove", {})),
                onDismissRequest = { open = false },
                message = "Its titles stay in the library.",
            )
        }

        val control = compose.onNodeWithTag(ControlTag).getUnclippedBoundsInRoot()
        assertTrue(compose.onNodeWithText("Remove this collection?").getUnclippedBoundsInRoot().top > control.bottom)
        compose.onNodeWithText("Its titles stay in the library.").assertExists()

        compose.onRoot().performTouchInput { click(Offset(10f, 590f)) }

        compose.runOnIdle { assertTrue(!open) }
    }

    @Test
    fun thePoint_reachesFromInsideThePanelToTheControlsEdge_onWhicheverSideThePanelStands() {
        val origin = PointedOrigin(PointTarget(Rect(120f, 100f, 180f, 140f)), Density(1f))

        val below = origin.point(Rect(0f, 153f, 300f, 253f))
        val above = origin.point(Rect(0f, -13f, 300f, 87f))

        assertEquals(Rect(137f, 140f, 163f, 162f), below.bounds)
        assertEquals(-1f, below.wedge, 0f)
        assertEquals(Rect(137f, 78f, 163f, 100f), above.bounds)
        assertEquals(1f, above.wedge, 0f)
    }

    @Test
    fun thePanel_growsWholeOutOfTheTipOfItsPoint() {
        val open = Rect(0f, 153f, 300f, 253f)
        val origin = PointedOrigin(PointTarget(Rect(120f, 100f, 180f, 140f)), Density(1f))

        assertEquals(Rect(Offset(150f, 140f), Size.Zero), origin.seed(open))
    }

    private fun render(top: Float, opened: @Composable (QuvenGlassMorphState) -> Unit = { Popover(it) }) {
        compose.setMenuContent {
            val state = rememberQuvenGlassMorphState()
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.offset(300.dp, top.dp).size(150.dp, 50.dp).quvenGlassAnchor(state).testTag(ControlTag))
                opened(state)
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun Popover(state: QuvenGlassMorphState) {
        QuvenGlassPopover(state, expanded = open, onDismissRequest = { open = false }) {
            BasicText("A panel that points at its control.", Modifier.size(280.dp, 80.dp).testTag(PanelTag))
        }
    }

    private companion object {
        const val ControlTag = "control"
        const val PanelTag = "panel"
    }

    // Where a popover stands in the window of an iPhone Air, whose bars take twice as much at the top as at the foot.
    private fun onIphone(size: IntSize, control: IntRect): IntOffset =
        PointingPlacement(27.dp, top = 68f, bottom = 878f).place(size, control, IntSize(420, 912), Density(1f))
}
