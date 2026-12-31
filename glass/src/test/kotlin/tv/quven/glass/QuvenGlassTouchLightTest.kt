package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuvenGlassTouchLightTest {

    @Test
    fun interactiveGlass_brightensItsOwnColoursUnderTheFinger_andPlainGlassFollowsNoFinger() {
        val interactive = QuvenGlassStyle.Standard.interactive()

        assertFalse(QuvenGlassStyle.Standard.followsFinger)
        assertTrue(interactive.followsFinger)
        assertEquals(QuvenGlassStyle.Standard.forButtons().touchGlow, interactive.touchGlow, 0f)
        assertTrue(interactive.touchPassesThrough)
    }

    @Test
    fun aSurfaceDrawnByItsContainer_carriesItsFingersLightWhereTheContainerDrawsIt() {
        val light = TouchLight(Offset(10f, 20f), sigma = 95f, PressShine.None)

        assertEquals(Offset(110f, 70f), light.translate(Offset(100f, 50f)).at)
    }
}
