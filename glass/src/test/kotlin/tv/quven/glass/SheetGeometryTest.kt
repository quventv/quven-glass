package tv.quven.glass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
        assertSame(SheetFurniture.Drawn, geometry.furniture)
        assertEquals("a card keeps its width", 1f, geometry.scaleAt(367.5f), 0f)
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

        assertSame(SheetFurniture.Drawn, geometry.furniture)
        assertEquals(Rect(8f, 381.6f, 392f, 792f), geometry.boundsAt(381.6f))
        assertEquals("full height reaches the sides", Rect(0f, 24f, 400f, 800f), geometry.boundsAt(24f))
    }

    @Test
    fun aPhonesSheet_isDrawnAsMuchSmallerAsItIsNarrower() {
        val geometry = sheetIn(420f, 912f)

        assertEquals("the words of an iPhone's at half height", 0.962f, geometry.scaleAt(geometry.topOf(QuvenGlassSheetDetent.Medium)), 0.001f)
        assertEquals("its own size at full height", 1f, geometry.scaleAt(geometry.topOf(QuvenGlassSheetDetent.Large)), 0f)
    }

    @Test
    fun theFootOfAPhonesSheet_runsAlongTheScreensCorners() {
        assertEquals("an iPhone Air's, 62 pt", 54f, footCornerOn(screenCorner = 62f), 0.01f)
        assertEquals("a screen less round than the sheet", 40f, footCornerOn(screenCorner = 38f), 0.01f)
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

    private fun footCornerOn(screenCorner: Float): Float =
        (sheetIn(420f, 912f, screenCorner).shape as RoundedCornerShape).bottomStart.toPx(Size(404f, 469f), Density(1f))

    private fun sheetIn(width: Float, height: Float, screenCorner: Float = 40f): SheetGeometry =
        SheetGeometry.of(width, height, topInset = 24f, screenCorner, Density(1f))
}
