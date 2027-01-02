package tv.quven.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuvenGlassStyleTest {

    private val density = Density(2f)
    private val style = QuvenGlassStyle(
        thinFrost = QuvenGlassFrost(sharp = 1.dp, wide = 10.dp, share = 0.6f),
        thickFrost = QuvenGlassFrost(sharp = 3.dp, wide = 20.dp, share = 0.4f),
        largeFrost = QuvenGlassFrost(sharp = 3.dp, wide = 30.dp, share = 0.2f),
        thinSize = 60.dp,
        thickFrostSize = 100.dp,
        largeFrostSize = 200.dp,
    )

    @Test
    fun aRim_isTheMaterialsOwn_mirroringTheFrostedPage_heighteningTheClear_andWhiteOnALens() {
        assertEquals(QuvenGlassRim.Frosted, QuvenGlassStyle.Standard.rim)
        assertEquals(QuvenGlassRim.Frosted, QuvenGlassStyle.Standard.tinted(Color.Red).rim)
        assertEquals(QuvenGlassRim.Clear, QuvenGlassStyle.Clear.rim)
        assertEquals("a lens has the light of any rim and mirrors nothing", QuvenGlassRim.Frosted.copy(mirrors = 0f, bites = 0f, rings = 0.65f), GlassLensThumb.LensMaterial.rim)
        assertEquals("a lens catches as much light as any glass", QuvenGlassStyle.Standard.specular, GlassLensThumb.LensMaterial.specular, 0f)
    }

    @Test
    fun clearGlass_blursLess_theLargerItIs() {
        val sigmas = listOf(36f, 62f, 100f, 140f, 170f).map { QuvenGlassStyle.Clear.frostFor(it, Density(1f)).sharp.value }

        assertEquals(sigmas.sortedDescending(), sigmas)
        assertEquals(1.3f, sigmas.first(), 0.001f)
        assertEquals(1.18f, sigmas.last(), 0.001f)
    }

    @Test
    fun theHaze_growsWithTheGlass_fromNoneInAControl_andReachesFartherTheTallerItStands() {
        val standard = QuvenGlassStyle.Standard

        assertEquals(0f, standard.frostFor(62f, Density(1f)).haze, 0f)
        assertEquals("nor in a large button", 0f, standard.frostFor(70f, Density(1f)).haze, 0f)
        assertEquals("half way between a large button and a menu", standard.largeFrost.haze / 2f, standard.frostFor(105f, Density(1f)).haze, 0.001f)
        assertEquals(standard.largeFrost.haze, standard.frostFor(140f, Density(1f)).haze, 0f)
        assertEquals(standard.largeFrost.haze, standard.frostFor(400f, Density(1f)).haze, 0f)
        assertEquals(40f, standard.frostFor(100f, Density(1f)).farther.value, 0.01f)
        assertEquals("the same in points on a denser screen", 104f, standard.frostFor(780f, Density(3f)).farther.value, 0.01f)
        assertEquals("a bar takes no colour from further than this", 16.dp, standard.frostFor(62f, Density(1f)).around)
        assertEquals(36.dp, standard.frostFor(100f, Density(1f)).around)
        assertEquals(90.dp, standard.frostFor(400f, Density(1f)).around)
    }

    @Test
    fun theFrost_holdsUpToThinGlass_passesInProportion_andHoldsFromLargeGlass() {
        assertEquals(style.thinFrost, style.frostFor(80f, density))
        assertEquals(style.thinFrost, style.frostFor(120f, density))
        assertEquals(15.dp, style.frostFor(160f, density).wide)
        assertEquals(style.thickFrost, style.frostFor(200f, density))
        assertEquals(25.dp, style.frostFor(300f, density).wide)
        assertEquals(style.largeFrost, style.frostFor(400f, density))
        assertEquals(style.largeFrost, style.frostFor(900f, density))
    }

    @Test
    fun aMaterialOfOneBlur_blursAlikeAtEverySize_asASidebarDoes() {
        val one = style.withBlur(3.dp)

        assertEquals(one.frostFor(40f, density), one.frostFor(900f, density))
        assertEquals(3.dp, one.frostFor(900f, density).sharp)
        assertEquals(0f, one.frostFor(900f, density).share, 0f)
    }

    @Test
    fun cloudedGlass_hasOneBlurAndOneToneAtEverySize_andKeepsItsLens() {
        val tone = QuvenGlassTone(lift = 0.06f, depth = 0f, gain = 0.6f, saturation = 0.81f)
        val clouded = QuvenGlassStyle.Standard.clouded(4.5.dp, tone)

        assertEquals(clouded.frostFor(40f, density), clouded.frostFor(900f, density))
        assertEquals(4.5.dp, clouded.frostFor(40f, density).sharp)
        assertEquals(listOf(tone, tone, tone), listOf(clouded.thinTone, clouded.thickTone, clouded.largeTone))
        assertEquals(QuvenGlassStyle.Standard.lens, clouded.lens)
    }

    @Test
    fun glassThatClears_showsThePageSharpAsItsToneLeaves_andKeepsItsGlowUntilTheEnd() {
        val whole = QuvenGlassStyle.Standard
        val toneless = whole.cleared(dull = 0f, tone = 0.5f, glow = 1f)
        val clear = whole.cleared(dull = 0f, tone = 0f, glow = 0f)

        assertEquals(whole, whole.cleared(dull = 1f, tone = 1f, glow = 1f))
        assertEquals(whole.thinFrost, toneless.largeFrost)
        assertEquals(whole.largeTone.depth / 2f, toneless.largeTone.depth, 0.001f)
        assertEquals("its edge bends the page half as far", 0.52f, toneless.lens.reach / whole.lens.reach, 0.01f)
        assertEquals("over less of its width", 0.68f, toneless.lens.bevel / whole.lens.bevel, 0.01f)
        assertEquals("and thin, a quarter as far", 0.25f, clear.lens.reach / whole.lens.reach, 0.001f)
        assertEquals(List(3) { QuvenGlassTone.None }, listOf(clear.thinTone, clear.thickTone, clear.largeTone))
        assertEquals(0f, clear.largeFrost.share, 0f)
        assertEquals(0f, clear.shadow.alpha, 0f)
        assertEquals(whole.rim, clear.rim)
    }

    @Test
    fun glassThatClears_showsAsMuchOfTheBarePageAsItIsTold_atEverySize() {
        val half = QuvenGlassStyle.Standard.cleared(dull = 1f, tone = 1f, glow = 1f, bare = 0.3f)

        listOf(44f, 66f, 300f).forEach { side -> assertEquals(0.3f, half.frostFor(side, density).bare, 0.001f) }
        assertEquals(0f, QuvenGlassStyle.Standard.frostFor(300f, density).bare, 0f)
    }

    @Test
    fun glassThatHasLostHalfItsGlow_letsBrightDetailsGiveWayAQuarterAsFar() {
        val whole = QuvenGlassStyle.Standard
        val half = whole.cleared(dull = 0f, tone = 0.5f, glow = 0.5f)

        assertEquals(whole.thinFrost.share / 2f, half.largeFrost.share, 0.001f)
        assertEquals(whole.thinFrost.yields / 4f, half.largeFrost.yields, 0.001f)
    }

    @Test
    fun clearingGlass_sparesBrightDetails_asFarAsItIsTold_whateverIsLeftOfItsGlow() {
        val whole = QuvenGlassStyle.Standard
        val sparing = whole.cleared(dull = 1f, tone = 1f, glow = 1f, yields = 0f)

        assertEquals(0f, sparing.largeFrost.yields, 0f)
        assertEquals(whole.largeFrost.copy(yields = 0f), sparing.largeFrost)
    }

    @Test
    fun aSidebar_blursDeeplyAtEverySize_withALitRim() {
        val sidebar = QuvenGlassStyle.Standard.forSidebars()

        assertEquals(sidebar.frostFor(40f, density), sidebar.frostFor(900f, density))
        assertEquals(145.dp, sidebar.frostFor(640f, density).sharp)
        assertEquals(0.2f, sidebar.rimLight, 0f)
    }

    @Test
    fun theStandardMaterial_isRegularGlassAtApplesDefaultOpacity_whichNeverTurnsLight() {
        val standard = QuvenGlassStyle.Standard

        assertEquals(standard, standard.withOpacity(0.5f))
        assertNull(standard.adaptation)
    }

    @Test
    fun aMoreOpaqueGlass_holdsWhiteLowerAndAMoreTranslucentOneLessSo() {
        val standard = QuvenGlassStyle.Standard

        assertTrue(whiteThrough(standard.withOpacity(1f).largeTone) < whiteThrough(standard.largeTone))
        assertTrue(whiteThrough(standard.withOpacity(0f).largeTone) > whiteThrough(standard.largeTone))
        assertTrue(standard.withOpacity(1f).thinFrost.glowsAlone)
        assertEquals(0f, standard.withOpacity(0f).thinFrost.colour, 0f)
    }

    @Test
    fun anOpacityBetweenTwoLevels_takesEachInProportion_andOneBeyondTheScaleIsHeldToIt() {
        val between = glassOpacityAt(0.75f)

        assertEquals((GlassOpacityLevels[1].largeTone.depth + GlassOpacityLevels[2].largeTone.depth) / 2f, between.largeTone.depth, 0.0001f)
        assertEquals(glassOpacityAt(1f).thickTone, glassOpacityAt(3f).thickTone)
        assertEquals(glassOpacityAt(0f).thickFrost, glassOpacityAt(-1f).thickFrost)
    }

    @Test
    fun theFinestFrost_softensAnEdgeOnEveryScreen_andACoarserOneAsManyPointsAsItIsGiven() {
        val finest = QuvenGlassStyle.Standard.thinFrost
        val coarse = QuvenGlassStyle.Standard.largeFrost

        listOf(1.5f, 2f, 2.625f, 3f).forEach { screen ->
            assertTrue("$screen", softens(finest.sharpOn(Density(screen))))
            assertEquals("$screen", coarse.sharp.value * screen, coarse.sharpOn(Density(screen)), 0.001f)
            assertEquals("$screen", 0f, QuvenGlassFrost.None.sharpOn(Density(screen)), 0f)
        }
    }

    @Test
    fun aBlurRadius_givesTheGaussianAsked_andNoneWhereNoneIsSmallEnough() {
        assertEquals(0f, blurRadius(0.4f), 0f)
        assertEquals(10f, blurRadius(10f * 0.57735f + 0.5f), 0.001f)
    }

    @Test
    fun aTrack_growsAlongItsLengthUnderTheFinger_lightsAroundIt_andDarkensItsChoice() {
        val track = QuvenGlassStyle.Standard.forTracks()

        assertEquals(0f, track.pressGrowth, 0f)
        val bars = listOf(DpSize(379.dp, 60.dp), DpSize(361.dp, 44.dp))
        assertEquals("a bar 60 dp tall grows by 14 as an iPhone's, one of 44 by 16 as an iPad's", listOf(14.2f, 16f), bars.map { (track.pressExpansionOn(it).value * 10).roundToInt() / 10f })
        assertEquals(QuvenGlassStyle.Standard.forButtons().touchGlow, track.touchGlow, 0f)
        assertEquals(QuvenGlassStyle.Standard.tabTone, track.platterTone)
        assertTrue(track.platterTone.gain < 1f && track.platterTone.saturation > 1f)
        assertEquals(0f, track.platter.red, 0f)
        assertEquals(Color.Red, QuvenGlassStyle.Standard.copy(tabPlatter = Color.Red).forTracks().platter)
        assertEquals(Color.Red, QuvenGlassStyle.Standard.copy(tabPlatter = Color.Red).forTabBarContainers().platter)
    }

    @Test
    fun glassThatLightsAboutTheFinger_hasNoOtherLightUnderAPress() {
        assertEquals(0.05f, QuvenGlassStyle.Standard.pressLight, 0f)
        with(QuvenGlassStyle.Standard) { listOf(forButtons(), forTracks(), forToolbarItems(), interactive()) }.forEach { assertEquals(0f, it.pressLight, 0f) }
    }

    @Test
    fun whereMotionIsReduced_aMaterialNoLongerGrows_andOtherwiseStaysAsItIs() {
        val track = QuvenGlassStyle.Standard.forTracks()

        val still = track.growingUnless(reduceMotion = true)

        assertEquals(0.dp, still.pressExpansion)
        assertEquals(0f, still.pressGrowth, 0f)
        assertEquals(track.touchLight, still.touchLight, 0f)
        assertEquals(track, track.growingUnless(reduceMotion = false))
    }

    private fun whiteThrough(tone: QuvenGlassTone): Float = tone.lift + tone.gain - tone.depth

    @Test
    fun aMenuUnderASubmenu_losesTheLightFromBelow_asFarAsItIsCovered() {
        val glass = QuvenGlassStyle.Standard

        val retreat = QuvenGlassSubmenuForm.OverRow.retreat

        assertEquals("nothing covers it", glass, glass.receded(retreat.at(0f)))
        assertEquals(0.7f, glass.receded(retreat.at(0.5f)).rim.below, 0.001f)
        assertEquals(0.4f, glass.receded(retreat.at(1f)).rim.below, 0.001f)
        assertEquals("the light from above stays", glass, glass.receded(retreat.at(1f)).let { it.copy(rim = it.rim.copy(below = 1f)) })
        assertEquals("beside its second menu it keeps its light", glass, glass.receded(QuvenGlassSubmenuForm.Beside.retreat))
    }
}
