package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SheetGeometryTest {

    private val density = Density(1f)

    @Test
    fun onAnIPadSizedWindow_theSheetFloatsAsTheSystemsDoes_atHalfAndAtFullHeight() {
        val geometry = SheetGeometry(820f, 24f, floatingSheet(1180f, 820f, density))

        assertEquals(368f, geometry.topOf(QuvenGlassSheetDetent.Medium), 0.01f)
        assertEquals(32f, geometry.topOf(QuvenGlassSheetDetent.Large), 0.01f)
        assertEquals(Rect(300f, 368f, 880f, 794.5f), geometry.boundsAt(368f, 1180f, 9f, 574f))
        assertEquals(Rect(300f, 32f, 880f, 794.5f), geometry.boundsAt(32f, 1180f, 9f, 574f))
        assertSame(SheetFurniture.Floating, geometry.furniture)
    }

    @Test
    fun aFloatingSheet_slidesDownWhole_onItsWayOut() {
        val geometry = SheetGeometry(820f, 24f, floatingSheet(1180f, 820f, density))

        assertEquals(426.5f, geometry.boundsAt(700f, 1180f, 9f, 574f).height, 0.01f)
    }

    @Test
    fun onAPhone_theSheetRisesFromTheBottomEdge_asBefore() {
        assertNull(floatingSheet(400f, 800f, density))
        assertNotNull(floatingSheet(1138f, 711f, density))
        val geometry = SheetGeometry(800f, 24f)

        assertSame(SheetFurniture.Rising, geometry.furniture)
        assertEquals(Rect(9f, 378.4f, 391f, 791f), geometry.boundsAt(378.4f, 400f, 9f, 574f))
    }
}
