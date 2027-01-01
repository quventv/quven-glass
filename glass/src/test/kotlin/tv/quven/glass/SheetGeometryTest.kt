package tv.quven.glass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.util.lerp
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
    fun aTabletsSheetOfFullHeightAlone_isACardInTheMiddle_eitherWayUp() {
        val beside = sheetIn(1180f, 820f, detents = FullHeight)
        val upright = sheetIn(820f, 1180f, detents = FullHeight)

        assertEquals(Rect(300f, 80f, 880f, 740f), beside.boundsAt(beside.topOf(QuvenGlassSheetDetent.Large)))
        assertEquals(Rect(120f, 260f, 700f, 920f), upright.boundsAt(upright.topOf(QuvenGlassSheetDetent.Large)))
        assertEquals("drawn down, it slides whole", Rect(120f, 439f, 700f, 1099f), upright.boundsAt(439f))
        assertEquals("it keeps off the top of a low window", 32f, sheetIn(1000f, 700f, detents = FullHeight).topOf(QuvenGlassSheetDetent.Large), 0f)
    }

    @Test
    fun aSheetOfFullHeightAlone_looksAsItDoesThere_whereverItStands() {
        val geometry = sheetIn(420f, 912f, topInset = 68f, detents = FullHeight)

        assertTrue(geometry.isOpaqueAt(600f))
        assertEquals("it keeps to the edges, and slides whole", Rect(0f, 349f, 420f, 1193f), geometry.boundsAt(349f))
        assertEquals("the page behind it, read with the sheet drawn down by 281 pt", 0.32f, geometry.dimAt(349f), 0.005f)
    }

    @Test
    fun onAPhone_theSheetRisesFromTheBottomEdge() {
        val geometry = sheetIn(400f, 800f)

        assertSame(SheetFurniture.Drawn, geometry.furniture)
        assertEquals(Rect(8f, 381.6f, 392f, 792f), geometry.boundsAt(381.6f))
        assertEquals("full height reaches the sides", Rect(0f, 24f, 400f, 800f), geometry.boundsAt(24f))
        assertEquals("on its way it slides whole", Rect(8f, 681.6f, 392f, 1092f), geometry.boundsAt(681.6f))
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
        assertEquals("on its way up, 1 pt off the edges", 61f, footCornerOn(screenCorner = 62f, drawn = 0.875f), 0.01f)
        assertEquals("a screen less round than the sheet", 40f, footCornerOn(screenCorner = 38f), 0.01f)
    }

    @Test
    fun atFullHeight_theFootOfAPhonesSheetIsSquare_soTheScreenShowsNowhereBelowIt() {
        listOf(0f, 38f, 62f).forEach { corner -> assertEquals("on a screen round by $corner", 0f, footCornerOn(corner, drawn = 1f), 0f) }
    }

    @Test
    fun aSheet_isGlassUpToHalfwayToFullHeight_andOpaqueBeyond() {
        listOf(sheetIn(420f, 912f), sheetIn(1180f, 820f)).forEach { geometry ->
            assertEquals("$geometry", listOf(false, false, true, true), listOf(0f, 0.46f, 0.5f, 1f).map { geometry.isOpaqueAt(geometry.topDrawn(it)) })
        }
    }

    @Test
    fun theScreenBehindASheet_isDimmedAlikeFromHalfHeightUp() {
        val geometry = sheetIn(420f, 912f)

        listOf(0f, 0.5f, 1f).forEach { drawn -> assertEquals("drawn up by $drawn", 0.48f, geometry.dimAt(geometry.topDrawn(drawn)), 0.001f) }
    }

    @Test
    fun onAPhoneOnItsSide_theSheetCoversTheWindow_atEitherHeight() {
        val geometry = sheetIn(912f, 420f)

        assertEquals(0f, geometry.topOf(QuvenGlassSheetDetent.Medium), 0f)
        assertEquals(Rect(0f, 0f, 912f, 420f), geometry.boundsAt(0f))
        assertTrue("it is opaque wherever it stands", geometry.isOpaqueAt(200f))
        assertEquals("the page behind it, read with the sheet 81 pt down", 0.39f, geometry.dimAt(81f), 0.005f)
        assertNull("it has one height, and nothing to draw it by", geometry.furniture.grabber)
    }

    @Test
    fun aLowWindowThatIsTallerThanWide_keepsThePhonesSheet() {
        assertTrue(sheetIn(400f, 440f) is RisingSheet)
    }

    private fun footCornerOn(screenCorner: Float, drawn: Float = 0f): Float =
        sheetIn(420f, 912f, screenCorner).let { geometry ->
            (geometry.shapeAt(geometry.topDrawn(drawn)) as RoundedCornerShape).bottomStart.toPx(Size(404f, 469f), Density(1f))
        }

    // The top of a sheet at a share of its way up.
    private fun SheetGeometry.topDrawn(share: Float): Float = lerp(topOf(QuvenGlassSheetDetent.Medium), topOf(QuvenGlassSheetDetent.Large), share)

    private fun sheetIn(
        width: Float,
        height: Float,
        screenCorner: Float = 40f,
        topInset: Float = 24f,
        detents: List<QuvenGlassSheetDetent> = HalfThenFullHeight,
    ): SheetGeometry = SheetGeometry.of(width, height, topInset, screenCorner, detents, Density(1f))

    private companion object {
        val HalfThenFullHeight = listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)
        val FullHeight = listOf(QuvenGlassSheetDetent.Large)
    }
}
