package tv.quven.glass

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTintTest {

    @Test
    fun aColour_coversThePage_andGainsAPartOfItsOwnLuminance() {
        val violet = GlassTint.of(Color(0xFF301840), follows = 1f)
        val orange = GlassTint.of(Color(0xFFE8540E), follows = 1f)

        assertEquals(0f, violet.through, 0f)
        assertLevels(violet.base, 48, 24, 64)
        assertLevels(violet.lift, 5, 5, 4)
        assertLevels(orange.lift, 2, 14, 20)
    }

    @Test
    fun anExactGrey_letsThePageThrough_andTheNearestColourDoesNot() {
        val grey = GlassTint.of(Color(0xFF808080), follows = 1f)
        val nearly = GlassTint.of(Color(0xFF787C80), follows = 1f)

        assertEquals(0.35f, grey.through, 0f)
        assertLevels(grey.base, 98, 98, 98)
        assertLevels(grey.lift, 46, 46, 46)
        assertEquals(0f, nearly.through, 0f)
        assertLevels(nearly.base, 120, 124, 128)
    }

    @Test
    fun aFlatFill_isItsColourEverywhere() {
        val fill = GlassTint.of(Color(0xFF9A9A9A), follows = 0f)

        assertLevels(fill.base, 154, 154, 154)
        assertLevels(fill.lift, 0, 0, 0)
        assertEquals(0f, fill.through, 0f)
    }

    private fun assertLevels(shares: FloatArray, vararg levels: Int) =
        assertArrayEquals(levels.map { it / 255f }.toFloatArray(), shares, 1f / 255f)
}
