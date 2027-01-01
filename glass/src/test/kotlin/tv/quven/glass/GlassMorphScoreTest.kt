package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Holds the menu's movement to the reference bounds: a menu hanging from its button and one rising from it. */
class GlassMorphScoreTest {

    @Test
    fun opening_passesWhereTheSystemsMenuDoes_shortOrTall() {
        // The time in milliseconds, then the body's bounds.
        val short = listOf(
            Frame(79, 39.5f, 103f, 76.5f, 73f), Frame(96, 38f, 106f, 107f, 93.5f), Frame(136, 34.5f, 112.5f, 161.5f, 122.5f), Frame(152, 33f, 113.5f, 184.5f, 131.5f),
            Frame(196, 30.5f, 105f, 230.5f, 143.5f), Frame(262, 26.5f, 94.5f, 256f, 147f), Frame(362, 26f, 89.5f, 255.5f, 146.5f),
        )
        val tall = listOf(Frame(114, 248.5f, 145.5f, 136.5f, 166.5f), Frame(156, 201.5f, 148.5f, 187.5f, 242.5f), Frame(222, 146f, 111.5f, 247.5f, 349f))

        short.forEach { it.isPassedBy(MorphScore.MenuOpening, Button, Rect(26.5f, 90f, 277.5f, 236f)) }
        tall.forEach { it.isPassedBy(MorphScore.MenuOpening, Rect(340f, 90f, 396.5f, 146f), Rect(142.5f, 90f, 394f, 446f)) }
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

        assertEquals("no finger asked for it", 12f, score.entry(null), 0f)
        assertEquals("drawn sooner, it waits as the system's does", 10f, score.entry(10f), 0f)
        assertEquals(60f, score.entry(60f), 0f)
        assertEquals("far too late to leap in", 81f, score.entry(240f), 0f)
        assertTrue(score.at(39f).height < 0.05f)
    }

    @Test
    fun aClosingMenu_standsOpenAsTheFingerLeaves_andIsJoinedOnItsWayByAFrameThatComesLate() {
        val score = MorphScore.MenuClosing

        assertEquals(MorphPose.Open, score.at(score.entry(null)))
        assertEquals(43f, score.entry(43f), 0f)
        assertEquals("a late frame leaps no further", 60f, score.entry(200f), 0f)
        assertTrue(score.at(43f).width < 0.95f)
    }

    @Test
    fun aClosingMenu_handsTheControlItsGlassBack_beforeTheBodyIsGone() {
        fun at(millis: Float) = MorphScore.MenuClosing.at(millis)
        val body = at(203f).bodyBetween(Button, ShortMenu, swellPx = 0f)

        assertEquals("all in the body", Rect.Zero, at(111f).discBeside(Button, body, ShortMenu, Density(1f)))
        val coming = at(203f).discBeside(Button, body, ShortMenu, Density(1f))
        assertTrue("smaller, and drawn towards the body: $coming", coming.width < Button.width && coming.center.x > Button.center.x)
        assertTrue(at(203f).glass > 0f)
        assertEquals(0f, at(253f).glass, 0f)
        val back = at(10_000f).discBeside(Button, Button, ShortMenu, Density(1f))
        assertEquals(Button.width, back.width, 0.01f)
        assertEquals(Button.left, back.left, 0.01f)
    }

    @Test
    fun aClosingMenu_isWhereTheSystemsIs_howeverTallItStood() {
        listOf(
            Frame(41, left = 155f, top = 123f, width = 237.5f, height = 330.5f),
            Frame(58, left = 170f, top = 141f, width = 221.5f, height = 302.5f),
            Frame(91, left = 197.5f, top = 151.5f, width = 192f, height = 254.5f),
            Frame(109, left = 216.5f, top = 151.5f, width = 172f, height = 222f),
            Frame(134, left = 245.5f, top = 146.5f, width = 140.5f, height = 174.5f),
            Frame(151, left = 263.5f, top = 142.5f, width = 121.5f, height = 145.5f),
        ).forEach { it.isPassedBy(MorphScore.MenuClosing, Rect(340f, 90f, 396.5f, 146f), Rect(142.5f, 90f, 394f, 446f)) }
        listOf(
            Frame(48, left = 27.5f, top = 108f, width = 234.5f, height = 144f),
            Frame(65, left = 28.5f, top = 114.5f, width = 218f, height = 140.5f),
            Frame(115, left = 32f, top = 112f, width = 167f, height = 126f),
            Frame(140, left = 33.5f, top = 106.5f, width = 138f, height = 113f),
        ).forEach { it.isPassedBy(MorphScore.MenuClosing, Button, Rect(26.5f, 90f, 277.5f, 236f)) }
    }

    @Test
    fun anOpeningMenu_leavesTheControlsGlassOnItsNearestCorner_andPassesItOn() {
        val score = MorphScore.MenuOpening
        val body = score.at(114f).bodyBetween(Button, ShortMenu, swellPx = 0f)
        val turned = score.at(114f).bodyBetween(Button.turnedOver(), ShortMenu.turnedOver(), swellPx = 0f)

        val pressed = score.at(0f).discBeside(Button, Button, ShortMenu, Density(1f))
        assertEquals("under the finger it is the control, grown", Button.width + 8f, pressed.width, 0.01f)
        assertEquals(Button.center.x, pressed.center.x, 0.01f)
        assertEquals(Rect(body.topLeft, Button.size), score.at(114f).discBeside(Button, body, ShortMenu, Density(1f)))
        assertEquals(turned.bottom, score.at(114f).discBeside(Button.turnedOver(), turned, ShortMenu.turnedOver(), Density(1f)).bottom, 0f)
        assertEquals(Rect.Zero, score.at(200f).discBeside(Button, body, ShortMenu, Density(1f)))
    }

    @Test
    fun aSubmenuTakenAlong_isGoneEdgeAndAll_whileTheMenusGlassStillShows() {
        val whole = QuvenGlassStyle.Standard
        fun at(millis: Float) = MorphScore.MenuClosing.at(millis)

        assertEquals("with the menu's at first", at(60f).clear(whole), at(60f).clearCarried(whole))
        assertEquals(0f, at(203f).clearCarried(whole).specular, 0f)
        assertEquals(0f, at(203f).clearCarried(whole).largeFrost.share, 0f)
        assertTrue(at(203f).clear(whole).largeFrost.share > 0f)
    }

    private fun assertAlike(expected: MorphPose, pose: MorphPose) {
        val apart = pose.since(expected)
        assertEquals("$pose", 0f, listOf(apart.x, apart.y, apart.width, apart.height, apart.even, apart.fall, apart.tone, apart.zoom, apart.bend).maxOf(::abs), 1e-5f)
        assertEquals(expected.past.value, pose.past.value, 1e-4f)
    }

    @Test
    fun aMovementCutShort_leansOnWhereTheBodyWas_untilTheLeanIsSpent() {
        val pose = MorphScore.MenuClosing.at(0f)
        val away = MorphScore.MenuOpening.at(200f).since(pose)

        assertAlike(MorphScore.MenuOpening.at(200f), pose.leaning(away, 1f))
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
