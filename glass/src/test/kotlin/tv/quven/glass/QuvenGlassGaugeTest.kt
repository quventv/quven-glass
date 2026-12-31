package tv.quven.glass

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuvenGlassGaugeTest {

    @Test
    fun `the page shows through the gap about an open ring's knob`() {
        val drawn = drawn(QuvenGlassGaugeStyle.Open, level = 0.5f)

        // Half way round, the knob stands at the top of the ring.
        assertEquals(Ring, drawn[Middle, Stroke])
        assertEquals(Page, drawn[Middle - GapReach, Stroke])
        assertEquals(Page, drawn[Middle + GapReach, Stroke])
    }

    @Test
    fun `an open ring draws nothing but its colour over the page`() {
        val drawn = drawn(QuvenGlassGaugeStyle.Open, level = 0.5f)

        val leastLight = (0 until Side * Side).minOf { place -> drawn[place % Side, place / Side].let { it.red + it.blue } }

        assertEquals(1f, leastLight, Rounding)
    }

    @Test
    fun `only a ring open at its foot holds a caption`() {
        assertEquals(listOf(QuvenGlassGaugeStyle.Open), QuvenGlassGaugeStyle.entries.filter { it.holdsCaption })
    }

    private fun drawn(style: QuvenGlassGaugeStyle, level: Float): PixelMap {
        val image = ImageBitmap(Side, Side)
        CanvasDrawScope().draw(Density(Scale), LayoutDirection.Ltr, Canvas(image), Size(Side.toFloat(), Side.toFloat())) {
            drawRect(Page)
            with(style) { drawRing(level, Ring) }
        }
        return image.toPixelMap()
    }

    private companion object {
        val Page = Color.Red
        val Ring = Color.Blue
        const val Scale = 4f
        const val Side = 232
        const val Middle = Side / 2

        // The middle of the ring's stroke, 5.5 dp wide, below its top.
        const val Stroke = 11

        // Between the knob, 2.75 dp in radius, and the end of the gap, 4.51 dp.
        const val GapReach = 15
        const val Rounding = 0.02f
    }
}
