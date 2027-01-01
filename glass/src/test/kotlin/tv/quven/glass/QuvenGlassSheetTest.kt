package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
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
@Config(application = Application::class, sdk = [34], qualifiers = "w400dp-h800dp")
class QuvenGlassSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(true)
    private var dismissals = 0
    private var detents by mutableStateOf(listOf<QuvenGlassSheetDetent>())
    private var window by mutableStateOf<Modifier>(Modifier.fillMaxSize())

    @Test
    fun aSheet_opensAtHalfTheWindow() {
        render()

        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals(root.bottom.value * HalfWindowTop, titleTop() - ContentOffset, Tolerance)
    }

    @Test
    fun drawnUp_theSheetRestsAtFullHeight() {
        render()

        compose.onNodeWithText(Title).performTouchInput { swipeUp(startY = top, endY = top - 600f, durationMillis = 300) }
        compose.waitForIdle()

        assertEquals(ContentOffset, titleTop(), Tolerance)
        assertEquals(0, dismissals)
    }

    @Test
    fun asTheWindowChanges_aSheetKeepsToItsRest() {
        render()

        window = Modifier.fillMaxWidth().height(ShorterWindow)
        compose.waitForIdle()
        assertEquals("at half height", ShorterWindow.value * HalfWindowTop + ContentOffset, titleTop(), Tolerance)

        compose.onNodeWithText(Title).performTouchInput { swipeUp(startY = top, endY = top - 600f, durationMillis = 300) }
        window = Modifier.fillMaxSize()
        compose.waitForIdle()
        assertEquals("drawn up", ContentOffset, titleTop(), Tolerance)
    }

    @Test
    fun theOutlineOfASheet_followsItsTop() {
        val detents = listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)
        val geometry = SheetGeometry.of(width = 420f, height = 912f, topInset = 68f, screenCorner = 62f, detents, Density(1f))
        var top = geometry.topOf(QuvenGlassSheetDetent.Medium)
        val outline = SheetOutline(geometry) { top }
        val foot = { GlassForm.of(outline, Size(404f, 469f), LayoutDirection.Ltr, Density(1f))?.bottomLeft }

        assertEquals("8 pt off the edges of a screen round by 62", 54f, foot())
        top = geometry.topOf(QuvenGlassSheetDetent.Large)
        assertEquals("where it fills them", 0f, foot())
    }

    @Test
    fun drawnDownPastItsLowestRest_theSheetAsksToClose() {
        render()

        compose.onNodeWithText(Title).performTouchInput { swipeDown(startY = top, endY = top + 500f, durationMillis = 200) }
        compose.waitForIdle()

        assertEquals(1, dismissals)
    }

    @Test
    fun aPressOnTheDimmedScreen_asksToClose() {
        render()

        compose.onRoot().performTouchInput { click(Offset(10f, 10f)) }

        compose.runOnIdle { assertEquals(1, dismissals) }
    }

    @Test
    fun aSheetNoLongerDrawn_slidesAway_andTheHostLetsItGo() {
        render()

        compose.runOnIdle { shown = false }
        compose.waitForIdle()

        compose.onNodeWithText(Title).assertDoesNotExist()
    }

    @Test
    fun accessibilityServices_canCloseTheSheet() {
        render()

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).onFirst().performSemanticsAction(SemanticsActions.Dismiss)

        compose.runOnIdle { assertEquals(1, dismissals) }
    }

    @Test
    fun theGrabber_isDrawnOnlyOnASheetOfMoreThanOneHeight() {
        render(listOf(QuvenGlassSheetDetent.Medium))
        compose.onNodeWithTag(GrabberTag).assertDoesNotExist()
        compose.onNodeWithText(Title).assertExists()

        detents = listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)
        compose.waitForIdle()
        compose.onNodeWithTag(GrabberTag).assertExists()
    }

    @Test(expected = IllegalStateException::class)
    fun aSheetWithNoHost_fails() {
        compose.setContent { QuvenGlassSheet(onDismissRequest = {}) {} }
        compose.waitForIdle()
    }

    private fun render(initial: List<QuvenGlassSheetDetent> = listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)) {
        detents = initial
        val host = QuvenGlassSheetHostState()
        compose.setGlassContent(LocalQuvenGlassSheetHost provides host) {
            Box(Modifier.fillMaxSize()) {
                if (shown) {
                    QuvenGlassSheet(onDismissRequest = { dismissals++; shown = false }, detents = detents) {
                        BasicText(Title, Modifier.testTag(Title))
                    }
                }
            }
            Box(window) { QuvenGlassSheetHost(host, backdrop = null) }
        }
        compose.waitForIdle()
        assertTrue(dismissals == 0)
    }

    private fun titleTop(): Float = compose.onNodeWithText(Title).getUnclippedBoundsInRoot().top.value

    private companion object {
        val ShorterWindow = 400.dp
        const val Title = "Sheet"
        const val HalfWindowTop = 0.477f
        const val ContentOffset = 24f
        const val Tolerance = 2f
    }
}
