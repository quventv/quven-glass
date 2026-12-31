package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34], qualifiers = "w800dp-h600dp")
class QuvenGlassSidebarTest {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(false)

    @Test
    fun aHiddenSidebar_drawsNothing() {
        render()

        compose.onNodeWithText(Title).assertDoesNotExist()
    }

    @Test
    fun aSidebarShown_standsInsetFromTheStart_asWideAsApplesIs() {
        render()

        compose.runOnIdle { shown = true }
        compose.waitForIdle()

        val bounds = compose.onNodeWithText(Title).getUnclippedBoundsInRoot()
        assertEquals(10f, bounds.left.value, 0.5f)
        assertEquals(10f, bounds.top.value, 0.5f)
        assertEquals(320f, (bounds.right - bounds.left).value, 0.5f)
    }

    @Test
    fun aSidebarComingIn_startsBeyondTheStartEdge_andEndsInPlace() {
        assertEquals(228, sidebarAway(0f, 228))
        assertEquals(114, sidebarAway(0.5f, 228))
        assertEquals(0, sidebarAway(1f, 228))
    }

    @Test
    fun aSplitViewsDetail_standsBesideTheSidebar_andTakesTheWholeWidthOnceItIsHidden() {
        shown = true
        compose.setGlassContent {
            QuvenGlassSplitView(shown, Modifier.fillMaxSize(), sidebar = { BasicText(Title) }, detail = { BasicText(Detail, Modifier.fillMaxSize()) })
        }
        compose.waitForIdle()

        assertEquals(330f, compose.onNodeWithText(Detail).getUnclippedBoundsInRoot().left.value, 0.5f)
        assertEquals(10f, compose.onNodeWithText(Title).getUnclippedBoundsInRoot().left.value, 0.5f)

        compose.runOnIdle { shown = false }
        compose.waitForIdle()

        assertEquals(0f, compose.onNodeWithText(Detail).getUnclippedBoundsInRoot().left.value, 0.5f)
        assertEquals(800f, compose.onNodeWithText(Detail).getUnclippedBoundsInRoot().right.value, 0.5f)
        compose.onNodeWithText(Title).assertDoesNotExist()
    }

    @Test
    fun aSplitViewsDetail_followsTheSidebarsEndEdge() {
        assertEquals(330, detailStart(1f, 330))
        assertEquals(165, detailStart(0.5f, 330))
        assertEquals(0, detailStart(0f, 330))
        assertEquals(330, detailStart(1.04f, 330))
    }

    @Test
    fun aSplitViewsSidebar_keepsClearOfItsInsets_andTheDetailStartsPastThemButStaysEdgeToEdge() {
        shown = true
        compose.setGlassContent {
            QuvenGlassSplitView(
                shown,
                Modifier.fillMaxSize(),
                sidebarInsets = WindowInsets(left = 30, top = 24, bottom = 16),
                sidebar = { BasicText(Title, Modifier.fillMaxSize()) },
                detail = { BasicText(Detail, Modifier.fillMaxSize()) },
            )
        }
        compose.waitForIdle()

        val sidebar = compose.onNodeWithText(Title).getUnclippedBoundsInRoot()
        assertEquals(40f, sidebar.left.value, 0.5f)
        assertEquals(34f, sidebar.top.value, 0.5f)
        assertEquals(574f, sidebar.bottom.value, 0.5f)
        val detail = compose.onNodeWithText(Detail).getUnclippedBoundsInRoot()
        assertEquals(360f, detail.left.value, 0.5f)
        assertEquals(0f, detail.top.value, 0.5f)
        assertEquals(600f, detail.bottom.value, 0.5f)
    }

    @Test
    fun aSidebarHidden_slidesAway_andLeavesNothing() {
        shown = true
        render()

        compose.runOnIdle { shown = false }
        compose.waitForIdle()

        compose.onNodeWithText(Title).assertDoesNotExist()
    }

    private fun render() {
        compose.setGlassContent {
            Box(Modifier.fillMaxSize()) {
                QuvenGlassSidebar(shown, backdrop = null) { BasicText(Title, Modifier.fillMaxSize()) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun aDockedSidebar_standsFlush_overADetailThatFillsTheParent_andSaysHowMuchItCovers() {
        var cover = Dp.Unspecified
        compose.setGlassContent {
            QuvenGlassSplitView(true, Modifier.fillMaxSize(), form = QuvenGlassSidebarForm.Docked, sidebar = { Box(Modifier.fillMaxSize().testTag("sidebar")) }) {
                cover = sidebarCover
                Box(Modifier.fillMaxSize().testTag("detail"))
            }
        }

        val sidebar = compose.onNodeWithTag("sidebar").getUnclippedBoundsInRoot()
        assertEquals(0f, sidebar.left.value, 0f)
        assertEquals(0f, sidebar.top.value, 0f)
        assertEquals(0f, compose.onNodeWithTag("detail").getUnclippedBoundsInRoot().left.value, 0f)
        assertEquals(sidebar.right, cover)
    }

    @Test
    fun aDockedSidebar_goesOnUnderTheWindowsInsets_andItsContentKeepsClear() {
        compose.setGlassContent {
            QuvenGlassSplitView(
                true,
                Modifier.fillMaxSize(),
                sidebarInsets = WindowInsets(left = 12.dp, top = 24.dp),
                form = QuvenGlassSidebarForm.Docked,
                sidebar = { Box(Modifier.fillMaxSize().testTag("sidebar")) },
            ) { Box(Modifier.fillMaxSize().testTag("cover").width(sidebarCover)) }
        }

        val content = compose.onNodeWithTag("sidebar").getUnclippedBoundsInRoot()
        assertEquals(12f, content.left.value, 0f)
        assertEquals(24f, content.top.value, 0f)
        assertEquals("the content keeps its whole width", 320f, content.width.value, 0f)
    }

    private companion object {
        const val Title = "Library"
        const val Detail = "Detail"
    }
}
