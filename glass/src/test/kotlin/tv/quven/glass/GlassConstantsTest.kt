package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** Holds the constants given to the program to the reference values, in points and in levels of 255. */
class GlassConstantsTest {

    @Test
    fun theRimOfClearGlass_showsWhatAppleGlassShowsThere() {
        // The shorter side, the depth and the reach there.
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
    fun aFrostedRimMirrorsAFifthOfItsHeightAway_andClearGlassNothing() {
        fun mirrored(style: QuvenGlassStyle, side: Float) = GlassConstants(style, side, 0f, Points).bevel.mirrored

        assertEquals(34f, mirrored(QuvenGlassStyle.Standard, 170f), 0.01f)
        assertEquals("small glass looks no nearer", 11.2f, mirrored(QuvenGlassStyle.Standard, 34f), 0.01f)
        assertEquals(0f, mirrored(QuvenGlassStyle.Clear, 170f), 0f)
    }

    @Test
    fun aGrey_showsAsAppleGlassShowsIt() {
        // The shorter side, the grey under the glass and the grey shown.
        val read = listOf(
            Triple(48f, 0, 32), Triple(48f, 64, 89), Triple(48f, 128, 134), Triple(48f, 192, 166), Triple(48f, 255, 185),
            Triple(170f, 0, 32), Triple(170f, 64, 81), Triple(170f, 128, 116), Triple(170f, 192, 129), Triple(170f, 255, 122),
        )

        read.forEach { (side, under, shown) ->
            assertEquals("side $side over $under", shown.toFloat(), greyThrough(constants(side), under / 255f) * 255f, 3.5f)
        }
    }

    @Test
    fun aWhiteLetterAndThePageBesideIt_showAsAppleGlassShowsThem() {
        // The opacity, the shorter side, the picture, its glow and the result.
        val read = listOf(
            Letter(0.5f, 51f, Rgb(255, 255, 255), Rgb(226, 113, 181), Rgb(231, 116, 185)),
            Letter(0.5f, 51f, Rgb(204, 31, 140), Rgb(219, 102, 176), Rgb(242, 75, 181)),
            Letter(0.5f, 70f, Rgb(255, 255, 255), Rgb(249, 121, 171), Rgb(242, 116, 164)),
            Letter(0.5f, 48f, Rgb(10, 10, 10), Rgb(44, 44, 44), Rgb(58, 58, 58)),
            Letter(0f, 51f, Rgb(255, 255, 255), Rgb(226, 113, 181), Rgb(218, 141, 187)),
            Letter(0f, 51f, Rgb(204, 31, 140), Rgb(219, 102, 176), Rgb(251, 45, 175)),
            Letter(0f, 70f, Rgb(255, 255, 255), Rgb(249, 121, 171), Rgb(225, 140, 172)),
            Letter(0f, 48f, Rgb(10, 10, 10), Rgb(44, 44, 44), Rgb(41, 41, 41)),
        )

        read.forEach { letter ->
            val glass = GlassConstants(QuvenGlassStyle.Standard.withOpacity(letter.opacity), letter.side, 0f, Points)
            assertArrayEquals("$letter", letter.shown.levels, colourThrough(glass, letter.picture.levels, letter.glow.levels), LevelsApart)
        }
    }

    @Test
    fun theToneOfRegularGlass_isTakenOfThePictureAndItsGlowMixed_atEverySizeAndOpacity() {
        val picture = floatArrayOf(40f, 190f, 90f)
        val glow = floatArrayOf(120f, 200f, 160f)

        for (opacity in listOf(0f, 0.3f, 0.5f, 0.75f)) for (side in listOf(48f, 66f, 85f, 200f)) {
            val style = QuvenGlassStyle.Standard.withOpacity(opacity)
            val glass = GlassConstants(style, side, 0f, Points)
            val share = style.frostFor(side, Points).share
            val mixture = FloatArray(3) { picture[it] + share * (glow[it] - picture[it]) }

            assertArrayEquals("$side at $opacity", colourThrough(glass, mixture, mixture), colourThrough(glass, picture, glow), 0.01f)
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
        assertEquals(LiquidGlassForm.Paired, LiquidGlassShader.formFor(listOf(still, still), glass, seeThrough = false))
        assertEquals(LiquidGlassForm.Joined, LiquidGlassShader.formFor(List(3) { still }, glass, seeThrough = false))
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

    private fun greyThrough(glass: GlassConstants, grey: Float): Float = colourThrough(glass, FloatArray(3) { grey * 255f }, FloatArray(3) { grey * 255f })[0] / 255f

    // As the program works it out, in levels.
    private fun colourThrough(glass: GlassConstants, picture: FloatArray, glow: FloatArray): FloatArray {
        val h = FloatArray(3) { glow[it] / 255f }
        val x = FloatArray(3) { (picture[it] / 255f).let { own -> own + glass.yields * minOf(h[it] - own, 0f) } }
        val luminance = luminanceOf(x)
        val around = luminanceOf(h)
        return FloatArray(3) {
            val left = x[it] * (glass.picture.own - glass.picture.loss * luminance + glass.shared * around) + glass.picture.light * luminance
            val lit = h[it] * (glass.aura.own - glass.aura.loss * around + glass.shared * luminance) + glass.aura.light * around
            (left + lit + glass.lift).coerceIn(0f, 1f) * 255f
        }
    }

    private fun luminanceOf(colour: FloatArray): Float = 0.2126f * colour[0] + 0.7152f * colour[1] + 0.0722f * colour[2]

    @Test
    fun glassGrownByAPress_keepsTheEdgeOfItsSizeAtRest() {
        val rest = GlassForm(Rect(0f, 0f, 50f, 50f), 25f, 25f, 25f, 25f)
        val grown = GlassSurface(rest.scaled(1.3f), glow = 1f, pill = null, restSide = rest.rect.minDimension)

        assertEquals(65f, grown.form.rect.minDimension, 0.001f)
        assertEquals(50f, grown.restSide, 0f)
        assertEquals(50f, GlassSurface(rest, glow = 0f, pill = null).restSide, 0f)
    }

    private fun surface(live: Boolean) = GlassSurface(GlassForm(Rect(0f, 0f, 48f, 48f), 24f, 24f, 24f, 24f), 0f, null, live = live)

    private data class Rgb(val red: Int, val green: Int, val blue: Int) {
        val levels: FloatArray get() = floatArrayOf(red.toFloat(), green.toFloat(), blue.toFloat())
    }

    private data class Letter(val opacity: Float, val side: Float, val picture: Rgb, val glow: Rgb, val shown: Rgb)

    private companion object {
        const val LevelsApart = 7f
        val Points = Density(1f)
    }
}
