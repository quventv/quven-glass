package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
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
        // An iPhone Air's window, its bars taking twice as much at the top as at the foot, and a control just below its middle.
        val placed = QuvenGlassMorphPlacement.aboveOrBelowCentred(gap = PopoverGap, edge = MenuEdge)
            .heldBetween(68f, 878f)
            .place(IntSize(280, 111), IntRect(150, 440, 260, 490), IntSize(420, 912), Density(1f))

        assertEquals(IntOffset(65, 440 - 13 - 111), placed)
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
        val origin = PointedOrigin(x = 150f, whenAbove = 100f, whenBelow = 140f, density = Density(1f))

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
        val origin = PointedOrigin(x = 150f, whenAbove = 100f, whenBelow = 140f, density = Density(1f))

        assertEquals(Rect(Offset(150f, 140f), Size.Zero), origin.seed(open))
    }

    private fun render(top: Float, opened: @Composable (QuvenGlassMorphState) -> Unit = { Popover(it) }) {
        val host = QuvenGlassMenuHostState()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f), LocalQuvenGlassMenuHost provides host) {
                val state = rememberQuvenGlassMorphState()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(300.dp, top.dp).size(150.dp, 50.dp).quvenGlassAnchor(state).testTag(ControlTag))
                    opened(state)
                }
                QuvenGlassMenuHost(host, backdrop = null)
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
}
