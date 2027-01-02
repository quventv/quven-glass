package tv.quven.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeldPlatterTest {

    private val platter = HeldPlatter(LayoutDirection.Ltr)

    @Test
    fun aBarThatHeldNoTrack_hasNoPlatter() {
        assertNull(pillAt(0.5f))
    }

    @Test
    fun aFoldingBar_leavesThePlatterWhereItStood_andTakesItAwayWithTheFaces() {
        platter.take { Held }

        val (resting, halfway, folded) = listOf(0f, 0.45f, 1f).map { pillAt(it)!! }

        assertEquals(Held, resting)
        // The capsule has sunk by a share of the inset.
        assertEquals(Held.rect.translate(-0.45f * Inset, -0.45f * Inset), halfway.rect)
        assertEquals(0.5f, halfway.alpha, 0.01f)
        assertEquals(0f, folded.alpha, 0f)
    }

    @Test
    fun aBarReadFromTheRight_leavesThePlatterWhereItStood_asItsStartStays() {
        val fromTheRight = HeldPlatter(LayoutDirection.Rtl).apply { take { Held } }

        val pill = pillAt(0.45f, fromTheRight)!!

        val capsuleLeft = Width - minimizingBarFold(0.45f, Width, Height, Inset).tabs.right
        assertEquals(Held.rect.left, capsuleLeft + pill.rect.left, 0.01f)
    }

    @Test
    fun facesThatShrink_takeThePlatterWithThem_aboutTheMiddleOfTheirStart() {
        platter.take { Held }
        val fold = tabsFold(0.5f, Width, Height, inset = 0f, scalesFaces = true, facesAlpha = 1f)

        val pill = platter.folding { fold }.pill(fold.facesSize)!!

        assertEquals(Held.rect.left * fold.facesScale, pill.rect.left, 0.01f)
        assertEquals(Height / 2f, pill.rect.center.y, 0.01f)
        assertEquals(Held.radius * fold.facesScale, pill.radius, 0.01f)
    }

    @Test
    fun aTabHeldWhileTheBarStandsFolded_hasThePlatterAsTheBarOpens() {
        platter.take { Held }
        val fold = minimizingBarFold(0f, Width, Height, Inset)

        val pill = platter.folding(moved = { 100f }) { fold }.pill(fold.facesSize)!!

        assertEquals(Held.rect.translate(100f, 0f), pill.rect)
    }

    @Test
    fun anOpeningBar_growsThePlatterOutOfItsCircle_theMiddleAheadOfTheEdges_withThePressLightInside() {
        listOf(LayoutDirection.Ltr, LayoutDirection.Rtl).forEach { direction ->
            var growth = PlatterGrowth(0f, light = 1f)
            val opening = HeldPlatter(direction, Inset) { growth }.apply { take { Held } }
            val circle = Size(Height - 2 * Inset, Height - 2 * Inset)
            val middle = if (direction == LayoutDirection.Ltr) Height / 2f else Width - Height / 2f

            val start = pillAt(0f, opening)!!
            assertEquals(circle, start.rect.size)
            assertEquals(middle, start.rect.center.x, 0.01f)
            assertEquals(1f, start.light)

            growth = PlatterGrowth(0.5f, light = 0.2f)
            val halfway = pillAt(0f, opening)!!
            assertEquals((circle.width + Held.rect.width) / 2f, halfway.rect.width, 0.01f)
            assertEquals(middle + 0.75f * (Held.rect.center.x - middle), halfway.rect.center.x, 0.01f)
            assertEquals(0.2f, halfway.light)
        }
    }

    @Test
    fun theTrackOfABarJustOpened_drawsThePlatterAsFarAsItHasCome_andKeepsNoLightInIt() {
        val opening = HeldPlatter(LayoutDirection.Ltr, Inset) { PlatterGrowth(0.9f, light = 0.1f) }
        val bar = Size(Width, Height)

        val standing = opening.standing { Held }.pill(bar)!!

        assertEquals(0.9f * Held.rect.width + 0.1f * (Height - 2 * Inset), standing.rect.width, 0.01f)
        assertNull(standing.light)
        assertEquals(Held, platter.standing { Held }.pill(bar))
    }

    private fun pillAt(progress: Float, of: HeldPlatter = platter): GlassPill? {
        val fold = minimizingBarFold(progress, Width, Height, Inset)
        return of.folding { fold }.pill(fold.facesSize)
    }

    private companion object {
        const val Width = 340f
        const val Height = 62f
        const val Inset = 7f
        val Held = GlassPill(Rect(4f, 4f, 100f, 58f), radius = 27f, alpha = 1f, lens = 0f, lift = 0f)
    }
}
