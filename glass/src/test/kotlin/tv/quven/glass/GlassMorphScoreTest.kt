package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds the menu's movement to the frames of an iPhone with iOS 27: a menu hanging from its button and one rising from it. */
class GlassMorphScoreTest {

    @Test
    fun opening_passesWhereTheSystemsMenuDoes_whetherItHangsOrRises() {
        // Milliseconds of the recording, then the body's left, top, width and height; the rising one was read 8 ms later.
        val hanging = listOf(
            Frame(142, 37f, 108f, 74f, 106f), Frame(175, 34f, 111f, 174f, 130f), Frame(208, 29f, 108f, 214f, 142f),
            Frame(258, 25f, 100f, 247f, 147f), Frame(333, 24f, 92f, 255f, 147f), Frame(500, 24f, 89f, 250f, 147f),
        )
        val rising = listOf(
            Frame(142, 34f, 330f, 95f, 134f), Frame(175, 30f, 301f, 194f, 160f), Frame(208, 28f, 292f, 225f, 177f),
            Frame(250, 25f, 294f, 247f, 188f), Frame(333, 24f, 304f, 255f, 192f), Frame(500, 24f, 308f, 250f, 189f),
        )

        hanging.forEach { it.isPassedBy(MorphScore.MenuOpening, Button, Rect(24f, 90f, 274f, 236f), later = -8) }
        rising.forEach { it.isPassedBy(MorphScore.MenuOpening, LowButton, Rect(24f, 308f, 274f, 496f), later = 0) }
    }

    @Test
    fun everyMovement_endsAtRest_whereTheOtherBegins() {
        assertEquals(MorphPose.Open, MorphScore.MenuOpening.at(10_000f))
        assertEquals(MorphPose.Open, MorphScore.MenuClosing.at(0f))
        assertEquals(MorphPose.Closed, MorphScore.MenuClosing.at(10_000f))
    }

    @Test
    fun aMovementCutShort_leansOnWhereTheBodyWas_untilTheLeanIsSpent() {
        val pose = MorphScore.MenuClosing.at(0f)
        val away = MorphScore.MenuOpening.at(200f).since(pose)

        assertEquals(MorphScore.MenuOpening.at(200f).x, pose.leaning(away, 1f).x, 1e-5f)
        assertEquals(pose, pose.leaning(away, 0f))
    }

    private class Frame(val millis: Int, val left: Float, val top: Float, val width: Float, val height: Float) {
        fun isPassedBy(score: MorphScore, control: Rect, panel: Rect, later: Int) {
            val body = score.at((millis + later).toFloat()).bodyBetween(control, panel, 0f)
            val apart = maxOf(kotlin.math.abs(body.left - left), kotlin.math.abs(body.top - top), kotlin.math.abs(body.width - width), kotlin.math.abs(body.height - height))
            assertTrue("at $millis ms the body stands at $body, $apart away", apart <= 10f)
        }
    }

    private companion object {
        val Button = Rect(24f, 90f, 80f, 146f)
        val LowButton = Rect(24f, 440f, 80f, 496f)
    }
}
