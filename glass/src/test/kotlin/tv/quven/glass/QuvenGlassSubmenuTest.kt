package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    fun aTabletsSubmenu_standsBesideItsMenu_levelWithItsEntry_andTheMenuStaysAsItIs() {
        render(metrics = QuvenGlassMenuMetrics.Tablet, left = 100f)
        val menu = boundsOf("Download")
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Share").assertCountEquals(1)
        assertEquals(menu, boundsOf("Download"))
        assertEquals(middleOf(boundsOf("Share")), middleOf(boundsOf("Message")), 1f)
        // Both names stand as far into their rows, so they part by the menu's width less what the two overlap.
        assertEquals(224f + 8.5f - 8.5f, boundsOf("Message").left.value - boundsOf("Share").left.value, 1f)
    }

    @Test
    fun aTabletsSubmenu_standsBeforeItsMenu_whereTheEndLeavesNoRoom() {
        render(metrics = QuvenGlassMenuMetrics.Tablet)
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()

        assertEquals(8.5f - 224f, boundsOf("Message").left.value - boundsOf("Share").left.value, 1f)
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

        assertEquals("the foot 49 off the window's, the last row 27 above it", 600f - 49f - 27f, middleOf(boundsOf("Message")), 1f)
    }

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun middleOf(bounds: DpRect): Float = (bounds.top.value + bounds.bottom.value) / 2f

    private fun render(top: Float = 40f, metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Phone, left: Float = 700f) {
        compose.setMenuContent(metrics) {
            Box(Modifier.offset(left.dp, top.dp).size(46.dp).quvenGlassAnchor(morph))
            QuvenGlassDropdown(state = morph, expanded = expanded, onDismissRequest = { expanded = false }) {
                QuvenGlassMenuItem("Download", {})
                QuvenGlassSubmenu("Share") {
                    QuvenGlassMenuItem("Message", { chosen = "Message" })
                    QuvenGlassMenuItem("Mail", { chosen = "Mail" })
                }
            }
        }
        compose.waitForIdle()
    }
}
