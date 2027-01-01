package tv.quven.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GlassPlacementTest {

    @Test
    fun aStandingOutline_keepsToItsPlace_whereItsNodeKeepsToWholePixels() {
        // The node stands at 10, 21 and is 30 by 17.
        val form = formOf(Rect(10.4f, 20.7f, 40.2f, 37.9f))!!

        assertEquals(0.4f, form.rect.left, Tolerance)
        assertEquals(-0.3f, form.rect.top, Tolerance)
        assertEquals(29.8f, form.rect.width, Tolerance)
        assertEquals(17.2f, form.rect.height, Tolerance)
        assertEquals("its ends are round", 8.6f, form.topLeft, Tolerance)
    }

    @Test
    fun aStandingOutline_onWholePixels_fillsItsNode() {
        assertEquals(Rect(0f, 0f, 30f, 16f), formOf(Rect(10f, 20f, 40f, 36f))!!.rect)
    }

    @Test
    fun aLens_keepsTheCornersOfItsRest_howeverTallItsMovementMakesIt() {
        val rest = lensOutline(Offset.Zero, Size(108f, 70f), stretch = 1f)
        val tall = lensOutline(Offset.Zero, Size(108f, 70f), stretch = 0.8f)
        val long = lensOutline(Offset.Zero, Size(108f, 70f), stretch = 1.25f)

        assertEquals(35f, rest.topLeftCornerRadius.y, Tolerance)
        assertEquals(35f, tall.topLeftCornerRadius.y, Tolerance)
        assertEquals(87.5f, tall.height, Tolerance)
        assertEquals("a thin one has round ends", 28f, long.topLeftCornerRadius.y, Tolerance)
        assertEquals(135f, long.width, Tolerance)
    }

    @Test
    fun aLensThatKeepsItsHeight_isOnlyDrawnOutByItsMovement() {
        val drawn = lensOutline(Offset.Zero, Size(108f, 70f), stretch = 1.25f, thinning = 1f)

        assertEquals(135f, drawn.width, Tolerance)
        assertEquals(70f, drawn.height, Tolerance)
        assertEquals(35f, drawn.topLeftCornerRadius.y, Tolerance)
    }

    private fun formOf(rect: Rect): GlassForm? = GlassForm.of(StandingOutline { RoundRect(rect, CornerRadius(rect.height / 2f)) }, Size.Zero, LayoutDirection.Ltr, Density(1f))

    private companion object {
        const val Tolerance = 0.0001f
    }
}
