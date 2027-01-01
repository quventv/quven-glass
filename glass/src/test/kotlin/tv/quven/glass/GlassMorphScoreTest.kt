package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds the menu's movement to the reference bounds: a menu hanging from its button and one rising from it. */
class GlassMorphScoreTest {

    @Test
    fun opening_passesWhereTheSystemsMenuDoes_shortOrTall() {
        // The time in milliseconds, then the body's bounds.
        val short = listOf(
            Frame(117, 37f, 102f, 85f, 79f), Frame(134, 38f, 106f, 107f, 94f), Frame(167, 36f, 109f, 154f, 121f), Frame(184, 35f, 110f, 177f, 129f),
            Frame(217, 32f, 108f, 216f, 141f), Frame(250, 25f, 100f, 247f, 147f), Frame(333, 24f, 92f, 255f, 147f), Frame(500, 24f, 89f, 250f, 147f),
        )
        val tall = listOf(Frame(134, 275f, 127f, 105f, 134f), Frame(167, 234f, 144f, 151f, 191f), Frame(217, 168f, 134f, 223f, 302f))

        short.forEach { it.isPassedBy(MorphScore.MenuOpening, Button, ShortMenu) }
        tall.forEach { it.isPassedBy(MorphScore.MenuOpening, Rect(340f, 90f, 396f, 146f), Rect(143f, 90f, 393f, 442f)) }
    }

    @Test
    fun aRisingMenu_opensAsAHangingOneDoes_turnedOver() {
        for (time in 0..500 step 25) {
            val pose = MorphScore.MenuOpening.at(time.toFloat())
            val hanging = pose.bodyBetween(Button, ShortMenu, swellPx = 0f)
            val rising = pose.bodyBetween(Button.turnedOver(), ShortMenu.turnedOver(), swellPx = 0f).turnedOver()

            listOf(hanging.left to rising.left, hanging.top to rising.top, hanging.right to rising.right, hanging.bottom to rising.bottom)
                .forEach { (one, other) -> assertEquals("at $time ms", one, other, 0.01f) }
        }
    }

    @Test
    fun everyMovement_endsAtRest_whereTheOtherBegins() {
        assertEquals(MorphPose.Open, MorphScore.MenuOpening.at(10_000f))
        assertEquals(MorphPose.Open, MorphScore.MenuClosing.at(0f))
        assertEquals(MorphPose.Closed, MorphScore.MenuClosing.at(10_000f))
    }

    @Test
    fun aMenuDrawnLate_entersItsMovementWhereTheSystemsMenuIsByThen_whileItStillStandsOnItsControl() {
        val score = MorphScore.MenuOpening

        assertEquals("no finger asked for it", 42f, score.entry(null), 0f)
        assertEquals("drawn sooner, it waits as the system's does", 10f, score.entry(10f), 0f)
        assertEquals(80f, score.entry(80f), 0f)
        assertEquals("far too late to leap in", 117f, score.entry(240f), 0f)
        assertTrue(score.at(75f).height < 0.05f)
    }

    @Test
    fun aClosingMenu_standsOpenAsTheFingerLeaves_andIsJoinedOnItsWayByAFrameThatComesLate() {
        val score = MorphScore.MenuClosing

        assertEquals(MorphPose.Open, score.at(score.entry(null)))
        assertEquals(56f, score.entry(56f), 0f)
        assertEquals("a late frame leaps no further", 72f, score.entry(200f), 0f)
        assertTrue(score.at(56f).width < 0.95f)
    }

    @Test
    fun aMovementCutShort_leansOnWhereTheBodyWas_untilTheLeanIsSpent() {
        val pose = MorphScore.MenuClosing.at(0f)
        val away = MorphScore.MenuOpening.at(200f).since(pose)

        assertEquals(MorphScore.MenuOpening.at(200f).x, pose.leaning(away, 1f).x, 1e-5f)
        assertEquals(pose, pose.leaning(away, 0f))
    }

    private class Frame(val millis: Int, val left: Float, val top: Float, val width: Float, val height: Float) {
        fun isPassedBy(score: MorphScore, control: Rect, panel: Rect) {
            val body = score.at(millis.toFloat()).bodyBetween(control, panel, 0f)
            val apart = maxOf(kotlin.math.abs(body.left - left), kotlin.math.abs(body.top - top), kotlin.math.abs(body.width - width), kotlin.math.abs(body.height - height))
            assertTrue("at $millis ms the body stands at $body, $apart away", apart <= 10f)
        }
    }

    private companion object {
        val Button = Rect(24f, 90f, 80f, 146f)
        val ShortMenu = Rect(24f, 90f, 274f, 236f)

        fun Rect.turnedOver(): Rect = Rect(left, -bottom, right, -top)
    }
}
