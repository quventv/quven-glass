package tv.quven.glass

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class PressShineTest {

    private val glass = QuvenGlassStyle.Standard.forButtons()

    @Test
    fun aControl_shinesWhole_aboutTheFingerAlone() {
        listOf(DpSize(56.dp, 56.dp), DpSize(113.dp, 51.dp), DpSize(101.dp, 44.dp)).forEach { size ->
            assertShine(PressShine(saturation = 2.51f, gain = 1.11f, light = 0.129f, everywhere = 0f), glass.shineOn(size))
            assertEquals(glass.touchLightSpread, glass.shineReachOn(size))
        }
    }

    @Test
    fun aLongerPiece_shinesByItsThickness_andALittleEverywhere() {
        // As read on an iPhone over glass of 91 levels of 255: how thick, the levels gained everywhere and at the finger, how far the light reaches.
        listOf(listOf(30f, 14f, 32f, 22.9f), listOf(40f, 13f, 34f, 31.8f), listOf(50f, 12.5f, 33f, 41.2f), listOf(62f, 11f, 31f, 52.3f), listOf(80f, 8.9f, 30f, 67.7f)).forEach { (thickness, everywhere, atFinger, reach) ->
            val size = DpSize(380.dp, thickness.dp)
            val shine = glass.shineOn(size)
            assertEquals("$thickness thick, its colours", 0.527f, shine.saturation, 0.001f)
            assertEquals("$thickness thick, at the finger", atFinger, shine.gain * 91f, 1f)
            assertEquals("$thickness thick, everywhere", everywhere, shine.everywhere * 255f, 0.6f)
            assertEquals("$thickness thick, how far", reach, glass.shineReachOn(size).value, 1f)
        }
        assertEquals("a button only just longer than a control", 0.047f, glass.shineOn(DpSize(125.dp, 51.dp)).everywhere, 0.001f)
    }

    @Test
    fun aPanel_shinesFainterStill_andFurther_andNowhereElse() {
        val panel = DpSize(340.dp, 160.dp)

        assertShine(PressShine(saturation = 0.326f, gain = 0.25f, light = 0f, everywhere = 0f), glass.shineOn(panel))
        assertEquals(93f, glass.shineReachOn(panel).value, 0.5f)
        assertEquals("however much thicker", glass.shineOn(panel), glass.shineOn(DpSize(380.dp, 260.dp)))
    }

    @Test
    fun aPieceBetweenTwoReadings_shinesAndGrowsBetweenThem() {
        val (slab, between, panel) = listOf(100, 130, 160).map { DpSize(240.dp, it.dp) }

        assertShine(PressShine(saturation = 0.64f, gain = 0.25f, light = 0.054f, everywhere = 0f), glass.shineOn(slab))
        assertEquals((glass.shineOn(slab).saturation + glass.shineOn(panel).saturation) / 2f, glass.shineOn(between).saturation, 0.001f)
        assertEquals((glass.pressExpansionOn(slab) + glass.pressExpansionOn(panel)).value / 2f, glass.pressExpansionOn(between).value, 0.01f)
    }

    @Test
    fun glassWhoseColoursDoNotBrighten_addsItsLightAlone() {
        val white = QuvenGlassStyle.Standard.copy(touchLight = 0.5f)

        assertShine(PressShine(saturation = 0f, gain = 0f, light = 0.5f, everywhere = 0f), white.shineOn(DpSize(44.dp, 44.dp)))
    }

    @Test
    fun glassGrowsAsFarAsAButton_andAPanelLess() {
        // As read on an iPhone: a piece 30 or 40 thick grows as a button does, a thicker one less.
        listOf(56 to 56, 380 to 30, 380 to 40).forEach { (width, height) -> assertEquals(glass.pressExpansion, glass.pressExpansionOn(DpSize(width.dp, height.dp))) }
        listOf(50 to 15.3f, 62 to 14f, 80 to 12f, 160 to 5f).forEach { (thickness, growth) ->
            assertEquals("$thickness thick", growth, glass.pressExpansionOn(DpSize(380.dp, thickness.dp)).value, 0.3f)
        }
    }

    @Test
    fun aMenu_lightsAboutAFingerAlike_howeverTallItStands() {
        val menu = QuvenGlassStyle.Standard.forMenus()

        for (size in listOf(DpSize(250.dp, 146.dp), DpSize(250.dp, 352.dp), DpSize(224.dp, 92.dp))) {
            assertShine(PressShine(saturation = 0.98f, gain = 0.59f, light = 0f, everywhere = 0f), menu.shineOn(size))
            assertEquals(90f, menu.shineReachOn(size).value, 0f)
        }
    }

    @Test
    fun anAlertAndASheet_lightLessThanAMenu_andAlike() {
        val alert = QuvenGlassStyle.Standard.forAlerts()
        val sheet = QuvenGlassStyle.Standard.forSheets()

        assertShine(PressShine(saturation = 0.367f, gain = 0.21f, light = 0.012f, everywhere = 0f), alert.shineOn(DpSize(319.dp, 152.dp)))
        assertEquals("a sheet is far larger", alert.shineOn(DpSize(319.dp, 152.dp)), sheet.shineOn(DpSize(392.dp, 452.dp)))
        assertEquals(95f, sheet.shineReachOn(DpSize(392.dp, 452.dp)).value, 0f)
    }

    private fun assertShine(expected: PressShine, shine: PressShine) {
        assertEquals("saturation", expected.saturation, shine.saturation, 0.005f)
        assertEquals("gain", expected.gain, shine.gain, 0.005f)
        assertEquals("light", expected.light, shine.light, 0.001f)
        assertEquals("everywhere", expected.everywhere, shine.everywhere, 0.001f)
    }
}
