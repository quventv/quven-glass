package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetGeometryTest {

    @Test
    fun onAnIPadSizedWindow_theSheetFloatsAsTheSystemsDoes_atHalfAndAtFullHeight() {
        val geometry = sheetIn(1180f, 820f)

        assertEquals(367.5f, geometry.topOf(QuvenGlassSheetDetent.Medium), 0.01f)
        assertEquals(32f, geometry.topOf(QuvenGlassSheetDetent.Large), 0.01f)
        assertEquals(Rect(300f, 367.5f, 880f, 794.5f), geometry.boundsAt(367.5f))
        assertEquals(Rect(300f, 32f, 880f, 794.5f), geometry.boundsAt(32f))
        assertSame(SheetFurniture.Floating, geometry.furniture)
    }

    @Test
    fun onAnIPadHeldUpright_halfHeightIsTheSameShareOfTheFullOne() {
        val geometry = sheetIn(820f, 1180f)

        assertEquals(525.9f, geometry.topOf(QuvenGlassSheetDetent.Medium), 0.01f)
        assertEquals(Rect(120f, 32f, 700f, 1154.5f), geometry.boundsAt(geometry.topOf(QuvenGlassSheetDetent.Large)))
    }

    @Test
    fun aFloatingSheet_slidesDownWhole_onItsWayOut() {
        assertEquals(427f, sheetIn(1180f, 820f).boundsAt(700f).height, 0.01f)
    }

    @Test
    fun onAPhone_theSheetRisesFromTheBottomEdge() {
        val geometry = sheetIn(400f, 800f)

        assertSame(SheetFurniture.Rising, geometry.furniture)
        assertEquals(Rect(9f, 378.4f, 391f, 791f), geometry.boundsAt(378.4f))
        assertEquals("full height reaches the sides", Rect(0f, 24f, 400f, 800f), geometry.boundsAt(24f))
    }

    @Test
    fun onAPhoneOnItsSide_theSheetCoversTheWindow_atEitherHeight() {
        val geometry = sheetIn(912f, 420f)

        assertEquals(0f, geometry.topOf(QuvenGlassSheetDetent.Medium), 0f)
        assertEquals(Rect(0f, 0f, 912f, 420f), geometry.boundsAt(0f))
        assertEquals("it is opaque wherever it stands", 1f, geometry.opacityAt(200f), 0f)
        assertEquals("the page behind it, read with the sheet 81 pt down", 0.39f, geometry.dimAt(81f), 0.005f)
        assertNull("it has one height, and nothing to draw it by", geometry.furniture.grabber)
    }

    @Test
    fun aLowWindowThatIsTallerThanWide_keepsThePhonesSheet() {
        assertTrue(sheetIn(400f, 440f) is RisingSheet)
    }

    private fun sheetIn(width: Float, height: Float): SheetGeometry = SheetGeometry.of(width, height, topInset = 24f, screenCorner = 40f, Density(1f))
}
