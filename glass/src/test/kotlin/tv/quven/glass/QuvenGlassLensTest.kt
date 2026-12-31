package tv.quven.glass

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class QuvenGlassLensTest {

    @Test
    fun theColoursOfALens_changePlacesOnAScreenOnItsSide_andKeepToTheLongEdges() {
        val lens = QuvenGlassLens(parting = 5.dp, partingAgainst = 0.2f, partingSides = 2.dp)

        fun red(isOnItsSide: Boolean, normalX: Float, normalY: Float): Pair<Float, Float> {
            val (acrossX, acrossY, downX, downY) = lens.partingAxes(isOnItsSide)
            return acrossX * normalX + acrossY * normalY to downX * normalX + downY * normalY
        }

        val upright = red(isOnItsSide = false, normalX = 0.6f, normalY = 0.8f)

        assertEquals("along a long edge, and a little along its normal", 5f to 0.5f, red(isOnItsSide = false, normalX = 0f, normalY = 1f))
        assertEquals("along a short edge, and against its normal", -1f to 2f, red(isOnItsSide = false, normalX = 1f, normalY = 0f))
        assertEquals("blue in the place of red", -upright.first to -upright.second, red(isOnItsSide = true, normalX = 0.6f, normalY = 0.8f))
    }
}
