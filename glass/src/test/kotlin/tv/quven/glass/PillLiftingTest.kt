package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

class PillLiftingTest {

    // The track lays its options 4 in from its edge.
    private val rect = Rect(4f, 4f, 84f, 58f)
    private val frame = PillFrame(left = 0f, right = 80f, top = 0f, bottom = 54f, restWidth = 80f, restHeight = 54f)

    @Test
    fun withinTheGlass_aPressedPillBendsAndSwellsTheTracksGlass() {
        val motion = liftedMotion()

        val pill = PillLifting.WithinGlass.pill(motion, frame, rect, radius = 27f)

        assertEquals(1f, pill.alpha, 0f)
        assertEquals(1f, pill.lens, 0f)
        assertEquals(1f, pill.lift, 0f)
    }

    @Test
    fun intoALens_aPillAtRestIsItsPlatter_andNeverBendsTheTracksGlass() {
        val pill = PillLifting.IntoLens(TabLens.Phone).pill(liftedMotion(), frame, rect, radius = 27f)

        assertEquals(rect, pill.rect)
        assertEquals(1f, pill.alpha, 0f)
        assertEquals(0f, pill.lens, 0f)
        assertEquals(0f, pill.lift, 0f)
    }

    @Test
    fun aTabBarsLens_growsByItsOwnMeasures_andSqueezesAsItSwingsPastItsRest() {
        val rest = Size(100f, 50f)

        val lifted = lensAbout(Offset.Zero, rest, growth = Size(20f, 16f), lift = 1f)
        assertEquals(120f, lifted.width, 0.01f)
        assertEquals(66f, lifted.height, 0.01f)
        val squeezed = lensAbout(Offset.Zero, rest, growth = Size(20f, 16f), lift = -0.3f)
        assertEquals(94f, squeezed.width, 0.01f)
        assertEquals(rest.width * rest.height, squeezed.width * squeezed.height, 0.1f)
    }

    @Test
    fun thePlatter_goesOnlyAsTheLensHasAllButLifted() {
        assertEquals(1f, platterUnder(-0.2f), 0f)
        assertEquals(1f, platterUnder(0.6f), 0f)
        assertEquals(0f, platterUnder(0.8f), 0f)
    }

    @Test
    fun aFlatPill_slidesAsAPlatter_andLeavesTheTracksGlassStill() {
        val motion = liftedMotion()

        val pill = PillLifting.Flat.pill(motion, frame, rect, radius = 27f)

        assertEquals(1f, pill.alpha, 0f)
        assertEquals(0f, pill.lens, 0f)
        assertEquals(0f, pill.lift, 0f)
        assertEquals(0f, PillLifting.Flat.trackLift(motion), 0f)
        assertEquals(1f, PillLifting.IntoLens(TabLens.Phone).trackLift(motion), 0f)
    }

    @Test
    fun aSelector_neverLiftsItsPill_whileATabBarLiftsARowsIntoALens() {
        val lens = PillLifting.IntoLens(TabLens.Phone)

        assertEquals(PillLifting.Flat, QuvenGlassTrackFeel.Selector.lifting(lens, liquid = true, reduceMotion = false, count = 3))
        assertEquals(lens, QuvenGlassTrackFeel.TabBar.lifting(lens, liquid = true, reduceMotion = false, count = 3))
        assertEquals(PillLifting.WithinGlass, QuvenGlassTrackFeel.TabBar.lifting(lens, liquid = true, reduceMotion = true, count = 3))
        assertEquals(0f, QuvenGlassTrackFeel.Selector.material(QuvenGlassStyle.Standard).pressGrowth, 0f)
        assertEquals("the words at the top of an iPad keep their size", 0f, QuvenGlassTrackFeel.TopTabBar.lens.magnifies, 0f)
        assertEquals("those of a phone on its side grow as upright", QuvenGlassTrackFeel.TabBar.lens.magnifies, QuvenGlassTrackFeel.CompactTabBar.lens.magnifies, 0f)
        assertEquals("a low bar has one edge of lens", QuvenGlassTrackFeel.TopTabBar.lens.material.lens, QuvenGlassTrackFeel.CompactTabBar.lens.material.lens)
    }

    private fun liftedMotion(): GlassPillMotion = GlassPillMotion().apply {
        runBlocking {
            alpha.snapTo(1f)
            press.snapTo(1f)
        }
    }

    @Test
    fun aGrownTrack_carriesWhatStandsOnItAwayFromItsMiddle() {
        val growth = TrackGrowth(DpSize(300.dp, 50.dp)) { 1.1f }

        assertEquals(Rect(-15f, -2.5f, 95f, 52.5f), growth.carried(Rect(0f, 0f, 100f, 50f), Density(1f)))
        assertEquals(Offset(150f, 25f), growth.carried(Rect(100f, 0f, 200f, 50f), Density(1f)).center)
        assertTrue(growth.isGrown)
        assertFalse("at rest its options are drawn as they are", TrackGrowth(DpSize(300.dp, 50.dp)) { 1f }.isGrown)
    }

    @Test
    fun onlyAPillThatLiftsIntoALens_magnifiesTheOptionItHolds_andNotBeforeItLifts() {
        listOf(PillLifting.Flat, PillLifting.WithinGlass, PillLifting.IntoLens(TabLens.Phone)).forEach { assertEquals(1f, it.magnification(), 0f) }
    }
}
