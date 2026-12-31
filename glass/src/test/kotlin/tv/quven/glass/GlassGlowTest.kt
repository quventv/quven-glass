package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The blurs a glow is made of, at the densities screens have. */
class GlassGlowTest {

    @Test
    fun aGlow_isMadeAtOnce_whereTheSystemBlursItAtTheSizeItIsAskedFor() {
        assertEquals(listOf(Blur(0.25f, 15f)), glowSteps(15f))
    }

    @Test
    fun aWiderGlow_isMadeAQuarterAtATime() {
        assertEquals(listOf(Blur(0.25f, 11.25f), Blur(0.0625f, 45f)), glowSteps(45f))
    }

    @Test
    fun noBlurOfAGlowOrItsHaze_isWiderThanTheSystemMakesByItself() {
        for (density in listOf(1f, 1.33f, 1.5f, 2f, 2.625f, 3f, 3.5f, 4f)) {
            val glow = glowSteps(15f * density)
            val blurs = listOf(Blur.None) + glow + glow.last().widenedTo(HazeSigma.value * density)
            blurs.zipWithNext { finer, wider -> assertTrue("$finer to $wider at $density", wider.spreadFrom(finer) <= Blur.Widest) }
        }
    }

    @Test
    fun aBlurMadeOfAnother_addsWhatThatOneLacks() {
        assertEquals("3, 4 and 5 at a quarter of the size", 1f, Blur(0.25f, 5f).spreadFrom(Blur(1f, 3f)), 0.001f)
        assertEquals("all of it, of the page itself", 2f, Blur(0.5f, 4f).spreadFrom(Blur.None), 0.001f)
    }
}
