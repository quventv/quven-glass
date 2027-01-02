package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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

        assertEquals("all in the body", Rect.Zero, at(93f).discBeside(Button, body, ShortMenu, Density(1f)))
        val coming = at(203f).discBeside(Button, body, ShortMenu, Density(1f))
        assertTrue("smaller, and drawn towards the body: $coming", coming.width < Button.width && coming.center.x > Button.center.x)
        assertTrue(at(203f).glass > 0f)
        assertEquals(0f, at(270f).glass, 0f)
        val back = at(10_000f).discBeside(Button, Button, ShortMenu, Density(1f))
        assertEquals(Button.width, back.width, 0.01f)
        assertEquals(Button.left, back.left, 0.01f)
    }

    @Test
    fun aLongControlsGlass_drawsInToACircle_asTheMenuLeavesIt_andIsDrawnOutAsItComesBack() {
        val group = Rect(0f, 0f, 102f, 44f)
        val panel = Rect(-150f, 0f, 100f, 200f)
        fun widthAt(score: MorphScore, millis: Float) = score.at(millis).run { discBeside(group, bodyBetween(group, panel, 0f), panel, Density(1f)).width }

        val leaving = listOf(0f, 39f, 81f, 114f, 164f).map { widthAt(MorphScore.MenuOpening, it) }
        val back = listOf(153f, 203f, 300f, 400f).map { widthAt(MorphScore.MenuClosing, it) }

        assertEquals(leaving.sortedDescending(), leaving)
        assertEquals("nearly a circle: $leaving", group.height, leaving.last(), 12f)
        assertEquals(back.sorted(), back)
        assertEquals(group.width, back.last(), 0.01f)
    }

    @Test
    fun aMenuThatLeavesOneButton_leavesTheGroupsGlassStandingAboutIt() {
        val group = Rect(0f, 0f, 102f, 44f)
        val seat = Rect(1f, 0f, 45f, 44f)
        val panel = Rect(-150f, 0f, 100f, 200f)
        val pose = MenuMotion.OfGroup.opening.at(81f)
        val body = pose.bodyBetween(seat, panel, swellPx = 0f)

        val glass = pose.discBeside(group, body, panel, Density(1f), seat)

        assertTrue("a button's own glass goes along", MorphScore.MenuOpening.at(81f).carriesDisc(isPart = false))
        assertTrue("it still holds the button: $glass", seat.center in glass)
        assertTrue("it has drawn in: $glass", glass.width < group.width)
    }

    @Test
    fun aLongControlsGlass_isDrawnOutFromTheButtonTheMenuWentBackInto() {
        val group = Rect(0f, 0f, 102f, 44f)
        val seat = Rect(1f, 0f, 45f, 44f)
        val pose = MenuMotion.OfGroup.closing.at(170f)

        assertEquals(seat.center, pose.copy(disc = 0f).discRest(group, seat))
        assertEquals(group.center, pose.copy(disc = 1f).discRest(group, seat))
        val circle = pose.copy(disc = 0.01f, past = 0.dp).discBeside(group, seat, Rect(-150f, 0f, 100f, 200f), Density(1f), seat)
        assertEquals("it stands at its button", seat.center.x, circle.center.x, 1f)
        val whole = pose.copy(disc = 1f, past = 0.dp).discBeside(group, seat, Rect(-150f, 0f, 100f, 200f), Density(1f), seat)
        assertEquals("whole, it stands in its own place", group.center.x, whole.center.x, 0.01f)
    }

    @Test
    fun aGroup_isNearlyWholeAgain_whileTheDropStillHangsFromIt_asOneGlass() {
        val closing = MenuMotion.OfGroup.closing
        val landing = closing.at(250f)

        assertTrue("the group has most of its width", landing.disc >= 0.75f)
        assertEquals("its own glass does not show over the drop's", 1f - landing.glass, landing.discShows(isPart = true), 0f)
        assertEquals("a whole control's does", landing.disc, landing.discShows(isPart = false), 0f)
        assertTrue("the drop still hangs from it", landing.y > 0f && landing.glass > 0f)
        assertEquals(MorphPose.Closed, closing.at(10_000f))
    }

    @Test
    fun aMenuOfAGroup_startsLaterThanAControls_andHangsLowerOnItsWay() {
        val whole = MorphScore.MenuOpening
        val part = MenuMotion.OfGroup.opening

        assertEquals("the group still stands whole", 0f, part.at(40f).width, 0f)
        assertTrue("it swings past its place", part.at(198f).y > 1f && whole.at(198f).y < 1f)
        assertEquals(MorphPose.Open, part.at(10_000f))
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
        val carried = score.at(114f).discBeside(Button, body, ShortMenu, Density(1f))
        assertEquals(body.topLeft, carried.topLeft)
        assertEquals("four fifths of the button", Button.width * 0.78f, carried.width, 0.5f)
        assertEquals(turned.bottom, score.at(114f).discBeside(Button.turnedOver(), turned, ShortMenu.turnedOver(), Density(1f)).bottom, 0f)
        assertEquals(Rect.Zero, score.at(214f).discBeside(Button, body, ShortMenu, Density(1f)))
    }

    @Test
    fun aControlsGlassGoneAlong_isASoftenedSquare_thatJoinsTheBodyALittleWayIn() {
        val pose = MorphScore.MenuOpening.at(114f)
        val glass = Rect(0f, 0f, 50f, 50f)
        val body = Rect(0f, 0f, 150f, 100f)

        assertEquals("it stands by itself as a capsule", 25f, MorphScore.MenuOpening.at(0f).discRadius(glass, isPart = false), 0f)
        assertTrue("its corners are a square's", pose.discRadius(glass, isPart = false) < 15f)
        assertEquals("a group's stays a capsule", 25f, pose.discRadius(glass, isPart = true), 0f)
        assertEquals(Rect(10f, 5f, 60f, 55f), pose.jointOf(glass, body, isPart = false))
        assertEquals("a group's joins it where it stands", glass, pose.jointOf(glass, body, isPart = true))
        assertEquals("one that is gone joins nothing", Rect.Zero, pose.jointOf(Rect.Zero, body, isPart = false))
    }

    @Test
    fun aControlsGlassGoneAlong_showsThePageSharper_asItsFaceGoes() {
        val whole = QuvenGlassStyle.Standard.forButtons()
        fun bareAt(millis: Float) = MorphScore.MenuOpening.at(millis).clearDisc(whole).thinFrost.bare

        assertEquals(whole.thinFrost.bare, bareAt(0f), 0f)
        assertTrue(bareAt(42f) in 0.15f..0.35f && bareAt(75f) in 0.7f..0.95f)
        assertEquals(1f, bareAt(131f), 0.001f)
    }

    @Test
    fun aPanelsContent_ridesUpInAShortPanel_andDownInATallOne_untilItStands() {
        val pose = MorphScore.MenuOpening.at(172f)

        assertTrue(pose.rideOf(148.dp) < 0.dp && pose.rideOf(356.dp) > 0.dp)
        assertEquals(0f, MorphPose.Open.rideOf(148.dp).value, 0f)
    }

    @Test
    fun aPanelsContent_standsLargerThanItsGlass_theLessTheMoreOfItIsOut() {
        val zooms = listOf(131f, 181f, 231f, 289f, 456f).map { MorphScore.MenuOpening.at(it).zoom }
        val frame = MorphFrame()
        frame.update(body = Rect(0f, 0f, 100f, 60f), radius = 0f, open = Rect(0f, 0f, 200f, 80f), recession = Recession.None)

        assertEquals(zooms.sortedDescending(), zooms)
        assertEquals("open, it is as large as its glass", 1f, zooms.last(), 0f)
        assertEquals("half as wide and three quarters as tall", 0.625f, frame.share, 0.001f)
        assertEquals("before the panel is laid out", 1f, MorphFrame().share, 0f)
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
        assertEquals(expected.join.value, pose.join.value, 1e-4f)
    }

    @Test
    fun theWordsOfAnOpeningMenu_bendAtItsEdgeUntilTheyComeIntoFocus_andThoseOfAClosingOneDoNot() {
        val bends = (164..339 step 25).map { MorphScore.MenuOpening.at(it.toFloat()).warp.value }

        assertEquals(bends.sortedDescending(), bends)
        assertTrue("the rim shows ${bends.first()} dp further in", bends.first() > 30f)
        assertEquals(0f, bends.last(), 0f)
        assertEquals(setOf(0f), (0..400 step 20).map { MorphScore.MenuClosing.at(it.toFloat()).warp.value }.toSet())
    }

    @Test
    fun theWordsSeeTheGlassAtTheirMiddle_asMuchSmallerAsTheyAreDrawnLarger() {
        val frame = MorphFrame().apply { update(Rect(30f, 40f, 230f, 140f), radius = 50f, open = ShortMenu, recession = Recession.None) }

        assertEquals(Rect(50f, 60f, 150f, 110f), frame.bodyInContent(Size(200f, 170f), zoom = 2f))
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
