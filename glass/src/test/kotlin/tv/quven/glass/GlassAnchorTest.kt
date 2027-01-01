package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class GlassAnchorTest {

    @get:Rule
    val compose = createComposeRule()

    private val opening = QuvenGlassMorphState()
    private val anchored = GlassPress()
    private val alone = GlassPress()

    @Test
    fun aPress_letsGoWhileAPanelShowsBesideItsControl_andOnAnotherControlDoesNot() {
        compose.setContent {
            Box(Modifier.quvenGlassAnchor(opening).letsGoForItsPanel(anchored))
            Box(Modifier.letsGoForItsPanel(alone))
        }

        assertEquals(listOf(false, false), whoLetGo(panel = 0f))
        assertEquals(listOf(true, false), whoLetGo(panel = 0.5f))
        assertEquals("the panel has gone", listOf(false, false), whoLetGo(panel = 0f))
    }

    @Test
    fun aPressWhoseControlLeavesWhileItsPanelShows_isHeldAgain() {
        var stands by mutableStateOf(true)
        compose.setContent { if (stands) Box(Modifier.quvenGlassAnchor(opening).letsGoForItsPanel(anchored)) }
        assertEquals(listOf(true, false), whoLetGo(panel = 1f))

        compose.runOnIdle { stands = false }

        assertEquals(listOf(false, false), whoLetGo(panel = 1f))
    }

    private fun whoLetGo(panel: Float): List<Boolean> {
        compose.runOnIdle { runBlocking { opening.progress.snapTo(panel) } }
        return compose.runOnIdle { listOf(anchored.isLetGo, alone.isLetGo) }
    }
}
