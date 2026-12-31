package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
    fun ink_isAddedToThreeFifthsOfTheLightUnderIt_weighedByItsOwnColour() {
        val blue = Color(0xFF0091FF)
        compose.setGlassContent {
            Row(Modifier.testTag(Screen)) {
                GlassColours.forEach { ground -> Box(Modifier.size(20.dp).background(ground)) { Box(Modifier.fillMaxSize().quvenGlassInk().background(blue)) } }
            }
        }

        // What an iPhone's chosen tab takes from the same glass, in levels of 255.
        listOf(79f, 61f, 67f, 55f).forEachIndexed { index, light ->
            val inked = compose.colourAt(Screen, index * 20 + 10, 10)
            assertEquals("over ${GlassColours[index]}", light, inked.red * 255f, 4f)
            assertEquals("the ink keeps its hue", 145f + light, inked.green * 255f, 4f)
        }
    }

    @Test
    fun aTabsLabel_isWhiteWhereWhole_andTakesTheGlasssLightAtItsEdges() {
        compose.setGlassContent {
            Row(Modifier.testTag(Screen).background(Color(48, 160, 48))) {
                listOf(1f, 0.5f).forEach { covered -> Box(Modifier.size(20.dp).quvenGlassLabel().background(Color.White.copy(alpha = covered))) }
            }
        }

        val whole = compose.colourAt(Screen, 10, 10)
        assertEquals(253f, whole.red * 255f, 2f)
        assertEquals(255f, whole.green * 255f, 1f)
        val edge = compose.colourAt(Screen, 30, 10)
        assertEquals("the weak colour, as under plain white", 151f, edge.red * 255f, 3f)
        assertEquals("the strong one, 17 above plain white", 224f, edge.green * 255f, 3f)
    }

    @Test
    fun aLabelInsideAnEnlargedNode_stillTakesTheGlasssLight() {
        compose.setGlassContent {
            Row(Modifier.testTag(Screen).background(Color(48, 160, 48))) {
                listOf(true, false).forEach { isEnlarged ->
                    Box(Modifier.size(20.dp).enlargedAsDrawn { isEnlarged }) { Box(Modifier.fillMaxSize().quvenGlassLabel().background(Color.White.copy(alpha = 0.5f))) }
                }
            }
        }

        assertEquals("the same as in a node at rest", compose.colourAt(Screen, 30, 10), compose.colourAt(Screen, 10, 10))
    }

    @Test
    fun ink_whereItCoversHalfAPixel_mixesTheGlassAndItsOwnValueByHalves() {
        val glass = 132f
        compose.setGlassContent {
            Box(Modifier.testTag(Screen).size(20.dp).background(GlassColours.first())) {
                Box(Modifier.fillMaxSize().quvenGlassInk().background(Color(0xFF0091FF).copy(alpha = 0.5f)))
            }
        }

        val edge = compose.colourAt(Screen, 10, 10)
        assertEquals("no line lighter than both", (glass + 0.6f * glass) / 2f, edge.red * 255f, 3f)
        assertEquals("the hue comes in by half", (glass + 145f + 0.6f * glass) / 2f, edge.green * 255f, 3f)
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

        // Grey, red, green and yellow glass, as an iPhone lights it under a held lens.
        val GlassColours = listOf(Color(132, 132, 132), Color(255, 102, 102), Color(33, 254, 33), Color(252, 252, 0))
    }
}
