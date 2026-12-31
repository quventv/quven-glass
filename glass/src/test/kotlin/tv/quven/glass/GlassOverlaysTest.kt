package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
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
        compose.setGlassContent {
            Box(Modifier.size(100.dp)) {
                Box(Modifier.size(40.dp).quvenGlassSource(page).background(Color.Red))
                // Drawn over the page and no part of it, as a bar of glass is.
                Box(Modifier.testTag(Screen).size(40.dp).background(Color.Green)) {
                    Box(Modifier.size(40.dp).quvenGlassSource(together, over = page)) { Box(Modifier.size(20.dp).background(Color.Blue)) }
                }
                Box(Modifier.offset(x = 60.dp).testTag(Recorded).size(40.dp).drawBehind { together.layer?.let { drawLayer(it) } })
            }
        }

        assertEquals(Color.Blue to Color.Red, cornersOf(Recorded))
    }

    @Test
    fun whatLiesBeneathASource_isNotDrawnAgain() {
        val page = QuvenGlassBackdrop()
        compose.setGlassContent {
            Box {
                Box(Modifier.size(40.dp).quvenGlassSource(page).background(Color.Red))
                Box(Modifier.testTag(Screen).size(40.dp).background(Color.Green).quvenGlassSource(QuvenGlassBackdrop(), beneath = listOf(page))) {
                    Box(Modifier.size(20.dp).background(Color.Blue))
                }
            }
        }

        assertEquals(Color.Blue to Color.Green, cornersOf(Screen))
    }

    @Test
    fun ink_isAddedToHalfTheLightOfWhatLiesUnderIt_whateverItsHue() {
        compose.setGlassContent {
            Box(Modifier.testTag(Screen).size(40.dp).background(Color(0f, 0.8f, 0f))) {
                Box(Modifier.size(20.dp).quvenGlassInk().background(Color(0.6f, 0f, 0f)))
            }
        }

        val (inked, bare) = cornersOf(Screen)
        val light = inked.blue
        assertEquals(0.24f, light, 0.05f)
        assertEquals(light, inked.green, 0.02f)
        assertEquals(0.6f + light, inked.red, 0.02f)
        assertEquals(0.8f, bare.green, 0.02f)
    }

    @Test
    fun aNodeEnlargedAsDrawn_standsWhereItWouldDrawnAnew() {
        compose.setGlassContent {
            Column(Modifier.testTag(Screen).background(Color.Black)) {
                listOf(true, false).forEach { isPicture ->
                    val corner = Modifier.drawBehind { drawRect(Color.White, size = Size(5f, 5f)) }
                    Box(Modifier.size(40.dp, 20.dp).scaledAbout({ 4f }) { Offset.Zero }.enlargedAsDrawn { isPicture }.then(corner))
                }
            }
        }

        val (pictured, anew) = listOf(0, 20).map { top -> listOf(1, 18, 22, 38).map { compose.colourAt(Screen, it, top + 10) } }

        assertEquals(listOf(Color.White, Color.White, Color.Black, Color.Black), anew)
        assertEquals(anew, pictured)
    }

    // The colours near the top start corner of a node and near its bottom end one.
    private fun cornersOf(tag: String): Pair<Color, Color> = compose.colourAt(tag, 10, 10) to compose.colourAt(tag, 30, 30)

    private companion object {
        const val Screen = "screen"
        const val Recorded = "recorded"
    }
}
