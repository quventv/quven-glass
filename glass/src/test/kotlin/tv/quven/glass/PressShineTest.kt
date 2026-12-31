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
    fun aLongerPiece_shinesAsATabBar_andALittleEverywhere() {
        listOf(DpSize(125.dp, 51.dp), DpSize(379.dp, 62.dp)).forEach { size ->
            assertShine(PressShine(saturation = 0.527f, gain = 0.312f, light = 0f, everywhere = 0.05f), glass.shineOn(size))
            assertEquals(53f, glass.shineReachOn(size).value, 0.5f)
        }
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
        val grown = listOf(DpSize(56.dp, 56.dp), DpSize(361.dp, 51.dp), DpSize(340.dp, 160.dp)).map { glass.pressExpansionOn(it) }

        assertEquals(listOf(glass.pressExpansion, glass.pressExpansion), grown.dropLast(1))
        assertEquals(5f, grown.last().value, 0.3f)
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
