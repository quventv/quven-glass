package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** Holds the constants the program is given to what an iPhone with iOS 27 shows, in points and in levels of 255. */
class GlassConstantsTest {

    @Test
    fun theRimOfClearGlass_showsWhatAppleGlassShowsThere() {
        // The shorter side, the depth inside the edge and how much further in the glass reads there.
        val read = listOf(
            Triple(36f, 0.5f, 17.2f), Triple(36f, 3.83f, 6.9f), Triple(36f, 7.17f, 2.5f),
            Triple(62f, 0.5f, 31.5f), Triple(62f, 5.5f, 12.6f), Triple(62f, 12.17f, 3.3f),
            Triple(100f, 0.5f, 46.8f), Triple(100f, 5.5f, 18.7f), Triple(100f, 12.17f, 4.8f), Triple(100f, 17.17f, 0.6f),
            Triple(170f, 0.5f, 46.7f), Triple(170f, 5.5f, 18.7f), Triple(170f, 20.17f, 0f),
        )

        read.forEach { (side, depth, further) -> assertEquals("side $side at $depth", further, shownFrom(QuvenGlassStyle.Clear, side, depth), 0.35f) }
    }

    @Test
    fun theRimOfRegularGlass_showsLessFarIn() {
        val read = listOf(
            Triple(48f, 1.83f, 12.3f), Triple(48f, 4.83f, 4.8f),
            Triple(62f, 0.83f, 21.8f), Triple(62f, 2.83f, 14.3f), Triple(62f, 5.83f, 7.1f),
            Triple(100f, 1.83f, 29.5f), Triple(100f, 5.83f, 14.6f),
            Triple(170f, 2.83f, 29.8f), Triple(170f, 5.83f, 17.1f),
        )

        read.forEach { (side, depth, further) -> assertEquals("side $side at $depth", further, shownFrom(QuvenGlassStyle.Standard, side, depth), 2.5f) }
    }

    @Test
    fun aLensWithoutReach_bendsNothing() {
        val flat = QuvenGlassStyle.Standard.copy(lens = QuvenGlassLens(reach = 0.dp))

        assertEquals(0f, GlassConstants(flat, 62f, 0f, Points).bevel.reach, 0f)
    }

    @Test
    fun aGrey_showsAsAppleGlassShowsIt() {
        // The shorter side, the grey under the glass and the grey the glass shows.
        val read = listOf(
            Triple(48f, 0, 32), Triple(48f, 64, 89), Triple(48f, 128, 134), Triple(48f, 192, 166), Triple(48f, 255, 185),
            Triple(170f, 0, 32), Triple(170f, 64, 81), Triple(170f, 128, 116), Triple(170f, 192, 129), Triple(170f, 255, 122),
        )

        read.forEach { (side, under, shown) ->
            assertEquals("side $side over $under", shown.toFloat(), greyThrough(constants(side), under / 255f) * 255f, 3.5f)
        }
    }

    @Test
    fun onlyThinGlass_turnsLight() {
        assertEquals(1f, GlassConstants(QuvenGlassStyle.Standard, 48f, 1f, Points).light, 0f)
        assertEquals(0f, GlassConstants(QuvenGlassStyle.Standard, 120f, 1f, Points).light, 0f)
    }

    @Test
    fun theLightestFormThatServes_drawsTheGlass() {
        val still = surface(live = false)
        val glass = QuvenGlassStyle.Standard

        assertEquals(LiquidGlassForm.Still, LiquidGlassShader.formFor(listOf(still), glass, seeThrough = false))
        assertEquals(LiquidGlassForm.Live, LiquidGlassShader.formFor(listOf(surface(live = true)), glass, seeThrough = false))
        assertEquals(LiquidGlassForm.Live, LiquidGlassShader.formFor(listOf(still), glass.copy(zoom = 0.8f), seeThrough = false))
        assertEquals(LiquidGlassForm.Live, LiquidGlassShader.formFor(listOf(still), glass, seeThrough = true))
        assertEquals(LiquidGlassForm.Joined, LiquidGlassShader.formFor(listOf(still, still), glass, seeThrough = false))
    }

    @Test
    fun atFullOpacity_theGlassShowsItsAuraAlone() {
        val opaque = QuvenGlassStyle.Standard.withOpacity(1f)

        assertTrue(opaque.thinFrost.glowsAlone)
        assertEquals(0f, GlassConstants(opaque, 48f, 0f, Points).picture.own, 1e-6f)
    }

    private fun constants(side: Float) = GlassConstants(QuvenGlassStyle.Standard, side, 0f, Points)

    // As the program works it out.
    private fun shownFrom(style: QuvenGlassStyle, side: Float, depth: Float): Float {
        val bevel = GlassConstants(style, side, 0f, Points).bevel
        val across = (1f - depth / bevel.width).coerceAtLeast(0f)
        return bevel.reach * (1f - sqrt(1f - across * across))
    }

    private fun greyThrough(glass: GlassConstants, grey: Float): Float =
        listOf(glass.picture, glass.aura).sumOf { copy -> (grey * (copy.own - copy.loss * grey + glass.shared * grey + copy.light)).toDouble() }.toFloat() + glass.lift

    @Test
    fun glassGrownByAPress_keepsTheEdgeOfItsSizeAtRest() {
        val rest = GlassForm(Rect(0f, 0f, 50f, 50f), 25f, 25f, 25f, 25f)
        val grown = GlassSurface(rest.scaled(1.3f), glow = 1f, pill = null, restSide = rest.rect.minDimension)

        assertEquals(65f, grown.form.rect.minDimension, 0.001f)
        assertEquals(50f, grown.restSide, 0f)
        assertEquals(50f, GlassSurface(rest, glow = 0f, pill = null).restSide, 0f)
    }

    private fun surface(live: Boolean) = GlassSurface(GlassForm(Rect(0f, 0f, 48f, 48f), 24f, 24f, 24f, 24f), 0f, null, live = live)

    private companion object {
        val Points = Density(1f)
    }
}
