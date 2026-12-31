package tv.quven.glass

import android.app.Application
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class MenuPaletteTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aPalette_drawsEachActionsGlyphOverItsName_andRunsTheOneChosen_closingTheMenu() {
        val chosen = mutableListOf<String>()
        var closed = 0
        compose.setGlassContent {
            QuvenGlassMenu(metrics = QuvenGlassMenuMetrics.Tablet, onChosen = { closed++ }) {
                MenuPalette(
                    listOf(
                        PaletteAction("Cut", rememberVectorPainter(EditGlyphs.Cut)) { chosen += "Cut" },
                        PaletteAction("Copy", rememberVectorPainter(EditGlyphs.Copy)) { chosen += "Copy" },
                    ),
                )
            }
        }

        val glyph = compose.onAllNodesWithTag(PaletteGlyphTag, useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        // The menu's inset of 8 above the palette, then the glyph centred 16.75 down, as on an iPad.
        assertEquals(8f + 16.75f - 11f, glyph.top.value, 0.5f)
        assertEquals(22f, glyph.height.value, 0.5f)
        assertEquals(22f, glyph.width.value, 0.5f)
        val name = compose.layoutOf("Copy").layoutInput.style
        assertEquals("smaller than a phone's, as on an iPad", 11.sp, name.fontSize)
        assertEquals(FontWeight.Medium, name.fontWeight)
        compose.onNodeWithText("Copy").performClick()

        compose.runOnIdle {
            assertEquals(listOf("Copy"), chosen)
            assertEquals(1, closed)
        }
    }
}
