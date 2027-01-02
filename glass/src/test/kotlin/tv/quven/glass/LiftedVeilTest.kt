package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiftedVeilTest {

    @Test
    fun aRisingCard_letsAThirdOfThePageThrough_soonAfterItSetsOff_andIsNeverDimmed() = with(LiftedVeil.Rising) {
        assertEquals(listOf(1f, 1f), listOf(0f, 1f).map(::opacity))
        val least = Shares.minBy(::opacity)
        assertEquals(0.64f, opacity(least), 0.02f)
        assertTrue("it is at its thinnest at $least", least in 0.3f..0.45f)
        assertEquals(setOf(0f), Shares.map(::over).toSet())
    }

    @Test
    fun aCardsShadow_staysBesideTheOpenMenu_andGoesWithIt() {
        assertEquals("as it was while the card was held", 1f, LiftedVeil.Rising.shadow(0f), 0f)
        assertEquals("the same on both ways", LiftedVeil.Rising.shadow(1f), LiftedVeil.Returning.shadow(1f), 0f)
        assertEquals("none once the card is back", 0f, LiftedVeil.Returning.shadow(0f), 0f)
    }

    @Test
    fun aReturningCard_letsAThirdOfThePageThrough_soonAfterItSetsOff_andNoneAtEitherEnd() = with(LiftedVeil.Returning) {
        assertEquals(1f, opacity(1f), 0f)
        assertEquals(1f, opacity(0f), 0f)
        val least = Shares.minBy(::opacity)
        assertEquals(0.66f, opacity(least), 0.02f)
        assertTrue("it is at its thinnest at $least", least in 0.7f..0.85f)
    }

    @Test
    fun aReturningCard_goesUnderTheDimmingAsItLands() = with(LiftedVeil.Returning) {
        val covered = Shares.reversed().map(::over)

        assertEquals(0f, covered.first(), 0f)
        assertEquals(1f, covered.last(), 0f)
        assertEquals(covered.sorted(), covered)
    }

    private companion object {
        val Shares = (0..20).map { it / 20f }
    }
}
