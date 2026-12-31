package tv.quven.glass

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class PressShineTest {

    private val glass = QuvenGlassStyle.Standard.forButtons()

    @Test
    fun aControl_shinesWhole_aboutTheFingerAlone() {
        listOf(DpSize(56.dp, 56.dp), DpSize(102.dp, 51.dp), DpSize(101.dp, 44.dp)).forEach { size ->
            assertShine(PressShine(saturation = 2.51f, gain = 1.11f, light = 0.129f, everywhere = 0f), glass.shineOn(size))
            assertEquals(glass.touchLightSpread, glass.shineReachOn(size))
        }
    }

    @Test
    fun aLongerPiece_shinesAsATabBar_andALittleEverywhere() {
        listOf(DpSize(114.dp, 51.dp), DpSize(379.dp, 62.dp)).forEach { size ->
            assertShine(PressShine(saturation = 0.527f, gain = 0.312f, light = 0f, everywhere = 0.05f), glass.shineOn(size))
            assertEquals(53f, glass.shineReachOn(size).value, 0.5f)
        }
    }

    @Test
    fun aPanel_shinesFainterStill_andFurther_andNowhereElse() {
        val panel = DpSize(340.dp, 160.dp)

        assertShine(PressShine(saturation = 0.395f, gain = 0.234f, light = 0f, everywhere = 0f), glass.shineOn(panel))
        assertEquals(92f, glass.shineReachOn(panel).value, 0.5f)
    }

    @Test
    fun glassWhoseColoursDoNotBrighten_addsItsLightAlone() {
        val white = QuvenGlassStyle.Standard.copy(touchLight = 0.5f)

        assertShine(PressShine(saturation = 0f, gain = 0f, light = 0.5f, everywhere = 0f), white.shineOn(DpSize(44.dp, 44.dp)))
    }

    private fun assertShine(expected: PressShine, shine: PressShine) {
        assertEquals("saturation", expected.saturation, shine.saturation, 0.005f)
        assertEquals("gain", expected.gain, shine.gain, 0.005f)
        assertEquals("light", expected.light, shine.light, 0.001f)
        assertEquals("everywhere", expected.everywhere, shine.everywhere, 0.001f)
    }
}
