package tv.quven.glass

import androidx.compose.ui.geometry.Rect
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
    fun aStandingCapsule_keepsToItsRectangle_whereItsNodeKeepsToWholePixels() {
        // The node of this rectangle stands at 10, 21 and is 30 by 17.
        val form = formOf(Rect(10.4f, 20.7f, 40.2f, 37.9f))!!

        assertEquals(0.4f, form.rect.left, Tolerance)
        assertEquals(-0.3f, form.rect.top, Tolerance)
        assertEquals(29.8f, form.rect.width, Tolerance)
        assertEquals(17.2f, form.rect.height, Tolerance)
        assertEquals("its ends are round", 8.6f, form.topLeft, Tolerance)
    }

    @Test
    fun aStandingCapsule_onWholePixels_fillsItsNode() {
        assertEquals(Rect(0f, 0f, 30f, 16f), formOf(Rect(10f, 20f, 40f, 36f))!!.rect)
    }

    private fun formOf(rect: Rect): GlassForm? = GlassForm.of(StandingCapsule { rect }, Size.Zero, LayoutDirection.Ltr, Density(1f))

    private companion object {
        const val Tolerance = 0.0001f
    }
}
