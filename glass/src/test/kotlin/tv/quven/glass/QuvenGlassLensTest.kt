package tv.quven.glass

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class QuvenGlassLensTest {

    @Test
    fun theColoursOfALens_turnWithThePanel_asOnAnIpadUprightAndOnItsSide() {
        val lens = QuvenGlassLens(parting = 5.dp)

        fun red(isOnItsSide: Boolean, normalX: Float, normalY: Float): Pair<Float, Float> {
            val (acrossX, acrossY, downX, downY) = lens.partingAxes(isOnItsSide)
            return acrossX * normalX + acrossY * normalY to downX * normalX + downY * normalY
        }

        // Turning the edge and what it gathers by a quarter is what turning the screen does.
        listOf(1f to 0f, 0f to 1f, 0.6f to 0.8f).forEach { (x, y) ->
            val upright = red(isOnItsSide = false, normalX = x, normalY = y)
            val turned = red(isOnItsSide = true, normalX = -y, normalY = x)

            assertEquals(-upright.second, turned.first, 0.001f)
            assertEquals(upright.first, turned.second, 0.001f)
        }
    }
}
