package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuvenGlassToneTest {

    // What the program computes for a grey of luminance [l] under a tone.
    private fun shown(tone: QuvenGlassTone, l: Float): Float = (tone.lift + tone.gain * l - tone.depth * l * l).coerceIn(0f, 1f)

    @Test
    fun glassOfEveryThickness_liftsBlackAlike_andHoldsWhiteDownTheMoreTheThickerItIs() {
        assertEquals(32f, shown(QuvenGlassTone.Thin, 0f) * 255f, 1f)
        assertEquals(185f, shown(QuvenGlassTone.Thin, 1f) * 255f, 2f)
        assertEquals(175f, shown(QuvenGlassTone.Thick, 1f) * 255f, 2f)
        assertEquals(121f, shown(QuvenGlassTone.Large, 1f) * 255f, 3f)
    }

    @Test
    fun middleTones_areBarelyMoved() {
        assertEquals(133f, shown(QuvenGlassTone.Thin, 128f / 255f) * 255f, 3f)
    }

    @Test
    fun aToneBetweenTwo_takesEachPropertyInProportion() {
        val between = lerpTone(QuvenGlassTone.Thin, QuvenGlassTone.Large, 0.5f)

        assertEquals((QuvenGlassTone.Thin.depth + QuvenGlassTone.Large.depth) / 2f, between.depth, 0.0001f)
        assertEquals((QuvenGlassTone.Thin.lift + QuvenGlassTone.Large.lift) / 2f, between.lift, 0.0001f)
    }

    @Test
    fun clearGlass_lightensTheBackdropALittle_andHoldsNothingDown() {
        assertEquals(32f, shown(QuvenGlassTone.Clear, 0f) * 255f, 1f)
        assertEquals(154f, shown(QuvenGlassTone.Clear, 128f / 255f) * 255f, 1f)
        assertEquals(255f, shown(QuvenGlassTone.Clear, 1f) * 255f, 0f)
    }

    @Test
    fun glassWithoutATone_leavesTheBackdropAsItIs() {
        assertTrue(listOf(0f, 0.3f, 1f).all { shown(QuvenGlassTone.None, it) == it })
    }
}
