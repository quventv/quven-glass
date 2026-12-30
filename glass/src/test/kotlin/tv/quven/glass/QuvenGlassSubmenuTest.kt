package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun middleOf(bounds: DpRect): Float = (bounds.top.value + bounds.bottom.value) / 2f

    private fun render(top: Float = 40f) {
        compose.setMenuContent(QuvenGlassMenuMetrics.Phone) {
            Box(Modifier.offset(700.dp, top.dp).size(46.dp).quvenGlassAnchor(morph))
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
