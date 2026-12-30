package tv.quven.glass

import android.app.Application
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What is drawn over glass, or between it and the page, and how it takes on what lies under it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34], qualifiers = "w400dp-h400dp")
class GlassOverlaysTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aSourceOverAnother_recordsBoth_andDrawsItselfAlone() {
        val page = QuvenGlassBackdrop()
        val together = QuvenGlassBackdrop()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                Box(Modifier.size(100.dp)) {
                    Box(Modifier.size(40.dp).quvenGlassSource(page).background(Color.Red))
                    // Drawn over the page and no part of it, as a bar of glass is.
                    Box(Modifier.testTag(Screen).size(40.dp).background(Color.Green)) {
                        Box(Modifier.size(40.dp).quvenGlassSource(together, beneath = listOf(page))) { Box(Modifier.size(20.dp).background(Color.Blue)) }
                    }
                    Box(Modifier.offset(x = 60.dp).testTag(Recorded).size(40.dp).drawBehind { together.layer?.let { drawLayer(it) } })
                }
            }
        }

        assertEquals(Color.Blue to Color.Red, cornersOf(Recorded))
    }

    @Test
    fun whatLiesBeneathASource_isNotDrawnAgain() {
        val page = QuvenGlassBackdrop()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                Box {
                    Box(Modifier.size(40.dp).quvenGlassSource(page).background(Color.Red))
                    Box(Modifier.testTag(Screen).size(40.dp).background(Color.Green).quvenGlassSource(QuvenGlassBackdrop(), beneath = listOf(page))) {
                        Box(Modifier.size(20.dp).background(Color.Blue))
                    }
                }
            }
        }

        assertEquals(Color.Blue to Color.Green, cornersOf(Screen))
    }

    @Test
    fun ink_isAddedToHalfOfWhatLiesUnderIt() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                Box(Modifier.testTag(Screen).size(40.dp).background(Color(0f, 0f, 0.8f))) {
                    Box(Modifier.size(20.dp).quvenGlassInk().background(Color(0.6f, 0f, 0f)))
                }
            }
        }

        val (inked, bare) = cornersOf(Screen)
        assertEquals(0.6f, inked.red, 0.02f)
        assertEquals(0.4f, inked.blue, 0.02f)
        assertEquals(0.8f, bare.blue, 0.02f)
    }

    // The colours near the top start corner of a node and near its bottom end one, drawn in software.
    private fun cornersOf(tag: String): Pair<Color, Color> {
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
        val at = node.boundsInRoot.topLeft
        val view = (node.root as ViewRootForTest).view
        return compose.runOnUiThread {
            val frame = createBitmap(view.width, view.height)
            view.draw(Canvas(frame))
            Color(frame.getPixel(at.x.toInt() + 10, at.y.toInt() + 10)) to Color(frame.getPixel(at.x.toInt() + 30, at.y.toInt() + 30))
        }
    }

    private companion object {
        const val Screen = "screen"
        const val Recorded = "recorded"
    }
}
