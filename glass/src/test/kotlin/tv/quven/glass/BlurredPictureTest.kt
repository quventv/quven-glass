package tv.quven.glass

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pictures of a page glass is blurred from. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class BlurredPictureTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun largeGlass_keepsItsHazeBesideItsGlow_andThinGlassKeepsNone() = drawing { graphics, page ->
        fun auraUnder(side: Float): GlassAura = GlassGlow(graphics).run {
            val frost = QuvenGlassStyle.Standard.frostFor(side, Density(1f))
            checkNotNull(recordLight(page, Rect(0f, 0f, 160f, 160f), Offset.Zero, frost, far = null)).shelvedFrom(left = 100f, gap = 4f)
        }

        val large = auraUnder(200f)
        assertEquals(1f, large.hazes, 0f)
        assertEquals("four pixels past the glow", large.glow.bounds.right + 4f, large.haze.bounds.left, 0f)
        assertEquals(large.haze.bounds.right, large.extent.width, 0f)
        assertTrue("the haze is the smaller picture", large.haze.scale < large.glow.scale)
        assertSame(BlurShelf.None, auraUnder(48f).haze)
    }

    @Test
    fun aPicture_coversAllItIsMadeOf_whereItsSizeIsNoWholeNumberOfPixels() = drawing { graphics, page ->
        val picture = BlurredPicture(graphics)
        picture.run { make(page, Rect(0f, 0f, 150f, 90f), Blur(0.0625f, 8f), TileMode.Mirror) }

        assertEquals(IntSize(10, 6), picture.layer.size)
        assertEquals("ten pixels make 150", 150f, picture.layer.size.width / picture.scale.scaleX, 0.001f)
        assertEquals("six make 90", 90f, picture.layer.size.height / picture.scale.scaleY, 0.001f)
    }

    // Runs [check] inside a drawing, where a picture can be made, over a page of 160 pixels each way.
    private fun drawing(check: DrawScope.(graphics: GraphicsContext, page: GraphicsLayer) -> Unit) {
        lateinit var graphics: GraphicsContext
        compose.setContent { graphics = LocalGraphicsContext.current }
        compose.runOnIdle {
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(ImageBitmap(Side, Side)), Size(Side.toFloat(), Side.toFloat())) {
                val page = graphics.createGraphicsLayer().apply { record(IntSize(Side, Side)) { drawRect(Color.Red) } }
                check(graphics, page)
            }
        }
    }

    private companion object {
        const val Side = 160
    }
}
