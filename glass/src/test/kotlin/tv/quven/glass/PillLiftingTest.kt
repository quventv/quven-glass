package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

class PillLiftingTest {

    private val rect = Rect(0f, 0f, 80f, 54f)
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
        val pill = PillLifting.IntoLens().pill(liftedMotion(), frame, rect, radius = 27f)

        assertEquals(rect, pill.rect)
        assertEquals(1f, pill.alpha, 0f)
        assertEquals(0f, pill.lens, 0f)
        assertEquals(0f, pill.lift, 0f)
    }

    @Test
    fun aTabBarsLens_growsInProportion_andSqueezesAsItSwingsPastItsRest() {
        val rest = Size(100f, 50f)

        val lifted = lensAbout(Offset.Zero, rest, 1f)
        assertEquals(119.5f, lifted.width, 0.01f)
        assertEquals(59.75f, lifted.height, 0.01f)
        val squeezed = lensAbout(Offset.Zero, rest, -0.3f)
        assertEquals(94.15f, squeezed.width, 0.01f)
        assertEquals(rest.width * rest.height, squeezed.width * squeezed.height, 0.1f)
    }

    @Test
    fun thePlatter_goesOnlyAsTheLensHasAllButLifted() {
        assertEquals(1f, platterUnder(-0.2f), 0f)
        assertTrue(platterUnder(0.7f) > 0.8f)
        assertEquals(0f, platterUnder(1f), 0f)
    }

    @Test
    fun aFlatPill_slidesAsAPlatter_andLeavesTheTracksGlassStill() {
        val motion = liftedMotion()

        val pill = PillLifting.Flat.pill(motion, frame, rect, radius = 27f)

        assertEquals(1f, pill.alpha, 0f)
        assertEquals(0f, pill.lens, 0f)
        assertEquals(0f, pill.lift, 0f)
        assertEquals(0f, PillLifting.Flat.trackLift(motion), 0f)
        assertEquals(1f, PillLifting.IntoLens().trackLift(motion), 0f)
    }

    @Test
    fun aSelector_neverLiftsItsPill_whileATabBarLiftsARowsIntoALens() {
        val lens = PillLifting.IntoLens()

        assertEquals(PillLifting.Flat, QuvenGlassTrackFeel.Selector.lifting(lens, liquid = true, reduceMotion = false, count = 3))
        assertEquals(lens, QuvenGlassTrackFeel.TabBar.lifting(lens, liquid = true, reduceMotion = false, count = 3))
        assertEquals(PillLifting.WithinGlass, QuvenGlassTrackFeel.TabBar.lifting(lens, liquid = true, reduceMotion = true, count = 3))
        assertEquals(0f, QuvenGlassTrackFeel.Selector.material(QuvenGlassStyle.Standard).pressGrowth, 0f)
    }

    private fun liftedMotion(): GlassPillMotion = GlassPillMotion().apply {
        runBlocking {
            alpha.snapTo(1f)
            press.snapTo(1f)
        }
    }
}
