package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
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
@Config(application = Application::class, sdk = [34], qualifiers = "w800dp-h600dp")
class QuvenGlassSubmenuTest {

    @get:Rule
    val compose = createComposeRule()

    private var expanded by mutableStateOf(true)
    private var chosen = ""
    private var hasSubmenuGone = false
    private val morph = QuvenGlassMorphState()

    @Test
    fun aSubmenuEntry_opensItsMenuOverTheRow_headedByItsName_andKeepsTheMenuOpen() {
        render()

        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        val row = compose.onAllNodesWithText("Share").onFirst().getUnclippedBoundsInRoot()
        val head = compose.onAllNodesWithText("Share").onLast().getUnclippedBoundsInRoot()
        assertEquals(middleOf(row) - 2f, middleOf(head), 1f)
        assertTrue(compose.onNodeWithText("Message").fetchSemanticsNode().layoutInfo.isPlaced)
        assertTrue(expanded)
    }

    @Test
    fun aPressOnTheHead_closesTheSubmenuAlone() {
        render()
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Share").onLast().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Message").assertDoesNotExist()
        assertTrue(expanded)
    }

    @Test
    fun aChoiceInTheSubmenu_runsIt_andClosesBothMenus() {
        render()
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Message").performClick()
        compose.waitForIdle()

        assertEquals("Message", chosen)
        assertTrue(!expanded)
    }

    @Test
    fun aPressOutsideBothMenus_closesThem_andChoosesNothing() {
        render(backdrop = QuvenGlassBackdrop())
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        compose.onRoot().performTouchInput { click(bottomLeft + Offset(20f, -20f)) }
        compose.waitForIdle()

        compose.onNodeWithText("Message").assertDoesNotExist()
        assertEquals("", chosen)
        assertTrue(!expanded)
    }

    @Test
    fun aMenuThatCloses_takesItsSubmenuAlong_untilItIsGone() {
        render()
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false

        compose.change { expanded = false }
        compose.mainClock.advanceTimeBy(150L)
        assertTrue("under way", morph.player.pose.width < 1f && !hasSubmenuGone)
        compose.onNodeWithText("Message").assertDoesNotExist()

        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(hasSubmenuGone)
    }

    @Test
    fun aMenuUnderItsSubmenu_recedesTowardsItsControl_andComesBack() {
        render()
        val before = boundsOf("Download")
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        val covered = boundsOf("Download")
        // Its control stands at its right, so its left comes in.
        assertTrue(covered.left > before.left)
        assertEquals(before.top.value, covered.top.value, 1f)

        compose.onAllNodesWithText("Share").onLast().performClick()
        compose.waitForIdle()
        assertEquals(before, boundsOf("Download"))
    }

    @Test
    fun aSubmenuOfARisingMenu_risesToo_itsEntriesFromTheFootUp_aboveTheMenusLast() {
        render(top = 500f)
        val last = boundsOf("Download")
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        assertTrue(boundsOf("Mail").top < boundsOf("Message").top)
        assertEquals(middleOf(last) - 12f, middleOf(boundsOf("Message")), 1f)
    }

    @Test
    fun aTabletsSubmenu_standsBesideItsMenu_levelWithItsEntry_andBothStandALittleSmaller() {
        render(metrics = QuvenGlassMenuMetrics.Tablet, left = 100f)
        val rows = middleOf(boundsOf("Share")) - middleOf(boundsOf("Download"))
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Share").assertCountEquals(1)
        assertEquals("the first menu's rows", 0.989f * rows, middleOf(boundsOf("Share")) - middleOf(boundsOf("Download")), 0.1f)
        assertEquals("the second's", 0.989f * rows, middleOf(boundsOf("Mail")) - middleOf(boundsOf("Message")), 0.1f)
        assertEquals(middleOf(boundsOf("Share")), middleOf(boundsOf("Message")), 1f)
        // The names part by the menu's width less the overlap.
        assertEquals(224f, boundsOf("Message").left.value - boundsOf("Share").left.value, 1f)
    }

    @Test
    fun aTabletsSubmenu_standsBeforeItsMenu_whereTheEndLeavesNoRoom() {
        render(metrics = QuvenGlassMenuMetrics.Tablet)
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        assertEquals(10.5f - 224f, boundsOf("Message").left.value - boundsOf("Share").left.value, 1f)
    }

    @Test
    fun aTabletsSubmenu_ofARisingMenu_listsFromTheFootUp_itsHighestEntryLevelWithItsOwn() {
        render(top = 400f, metrics = QuvenGlassMenuMetrics.Tablet, left = 100f)
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        assertTrue(boundsOf("Mail").top < boundsOf("Message").top)
        assertEquals(middleOf(boundsOf("Share")), middleOf(boundsOf("Mail")), 1f)
    }

    @Test
    fun aTabletsSubmenu_staysClearOfTheWindowsFoot() {
        render(top = 554f, metrics = QuvenGlassMenuMetrics.Tablet, left = 100f)
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        assertEquals("the foot 29 off the window's, the last row 27 above it", 600f - 29f - 27f, middleOf(boundsOf("Message")), 1f)
    }

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun middleOf(bounds: DpRect): Float = (bounds.top.value + bounds.bottom.value) / 2f

    private fun render(
        top: Float = 40f,
        metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Phone,
        left: Float = 700f,
        backdrop: QuvenGlassBackdrop? = null,
    ) {
        compose.setMenuContent(metrics, backdrop) {
            Box(Modifier.offset(left.dp, top.dp).size(46.dp).quvenGlassAnchor(morph))
            QuvenGlassDropdown(state = morph, expanded = expanded, onDismissRequest = { expanded = false }) {
                QuvenGlassMenuItem("Download", {})
                QuvenGlassSubmenu("Share") {
                    DisposableEffect(Unit) { onDispose { hasSubmenuGone = true } }
                    QuvenGlassMenuItem("Message", { chosen = "Message" })
                    QuvenGlassMenuItem("Mail", { chosen = "Mail" })
                }
            }
        }
        compose.waitForIdle()
    }
}
