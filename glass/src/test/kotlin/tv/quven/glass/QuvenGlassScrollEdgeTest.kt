package tv.quven.glass

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuvenGlassScrollEdgeTest {

    @Test
    fun theSoftEdge_darkensMostAtTheScreensEdge_andReachesAsFarUnderTheSystemsBars() {
        assertEquals(0.562f, SoftScrollEdge.dimmed(0f, bar = 122f), 0.001f)
        assertEquals(0.3f, SoftScrollEdge.dimmed(60f, bar = 122f), 0.01f)
        assertEquals(0f, SoftScrollEdge.dimmed(116f, bar = 122f), 0.001f)
        assertEquals(SoftScrollEdge.reach(86f), SoftScrollEdge.reach(122f), 0f)
    }

    @Test
    fun underATallerBar_theSoftEdgeStaysWholeFurtherIn_andFadesAlike() {
        val whole = (222f - 122f) * 0.49f

        assertEquals(SoftScrollEdge.dimmed(0f, bar = 222f), SoftScrollEdge.dimmed(whole, bar = 222f), 0.001f)
        assertEquals(SoftScrollEdge.dimmed(60f, bar = 122f), SoftScrollEdge.dimmed(60f + whole, bar = 222f), 0.001f)
        assertEquals(SoftScrollEdge.reach(122f) + whole, SoftScrollEdge.reach(222f), 0.001f)
    }

    @Test
    fun underAShortBar_theSoftEdgeReachesLess_asReadOnAnIpad() {
        mapOf(10f to 48f, 30f to 67.2f, 50f to 86.4f, 64f to 100f, 80f to 115.3f, 122f to 115.3f).forEach { (bar, reach) -> assertEquals(reach, SoftScrollEdge.reach(bar), 0.3f) }
        assertEquals("the same shade, drawn together", SoftScrollEdge.dimmed(60f, bar = 122f), SoftScrollEdge.dimmed(60f * SoftScrollEdge.reach(50f) / SoftScrollEdge.reach(122f), bar = 50f), 0.001f)
    }

    @Test
    fun theSoftEdge_blursEveryRowAtTheScreensEdge_andNoneWhereItEnds_theFinestLast() {
        val (veil, deep, haze) = SoftScrollEdge.blurs

        assertEquals(1f, veil.share(0f, 122f), 0f)
        assertEquals(1f, deep.share(0f, 122f), 0f)
        assertTrue(haze.share(0f, 122f) in 0.4f..0.6f)
        assertEquals(listOf(true, false, false), SoftScrollEdge.blurs.map { it.share(101f, 122f) > 0f })
        assertEquals(listOf(0f, 0f, 0f), SoftScrollEdge.blurs.map { it.share(116f, 122f) })
    }

    @Test
    fun theBlursOfAnEdge_goFromTheFinestToTheWidest() {
        QuvenGlassScrollEdgeStyle.entries.forEach { style -> assertEquals(style.look.blurs.map { it.sigma }.sorted(), style.look.blurs.map { it.sigma }) }
    }

    @Test
    fun aHardEdge_isAsTallAsItsBar_andSharpensTowardsItsLine() {
        val edge = HardScrollEdge()
        val (fine, deep) = edge.blurs

        assertEquals(122f, edge.reach(122f), 0f)
        assertEquals(1f, fine.share(122f, 122f), 0f)
        assertEquals("far from the line", 1f, deep.share(40f, 122f), 0f)
        assertEquals("on the line", 0f, deep.share(122f, 122f), 0f)
        assertEquals(0f, edge.dimmed(0f, bar = 122f), 0f)
    }

    @Test
    fun aHardEdge_takesTheColourOfAnApplication_andASoftOneNone() {
        assertEquals(Color.Red, HardScrollEdge().covered(Color.Red).cover)
        assertEquals(Color.Unspecified, SoftScrollEdge.covered(Color.Red).cover)
    }

    @Test
    fun theMatrixOfATone_showsWhiteAndRed_asTheToneDoes() {
        val matrix = QuvenGlassTone(lift = 0.03f, depth = 0f, gain = 0.402f, saturation = 0.501f).asColorMatrix()

        fun red(red: Float, green: Float, blue: Float) = matrix[0, 0] * red + matrix[0, 1] * green + matrix[0, 2] * blue + matrix[0, 4]

        assertEquals(110f, red(255f, 255f, 255f), 1f)
        assertEquals(130f, red(255f, 0f, 0f), 1.5f)
    }
}
