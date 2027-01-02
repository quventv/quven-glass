package tv.quven.glass

import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds the lenses to the shapes the system's own take on the same ways. */
class LensDropTest {

    @Test
    fun theLensOfASlider_isAsLongAsTheSystems_onItsWayAndAfterItStops() {
        val seen = seenAlong(LensGive.Control) { time -> Way.placeAt(time) }

        Shapes.forEach { (time, width, height) ->
            assertEquals("at $time ms", sqrt(width / LensWidth * LensHeight / height), seen.getValue(time - FilmDelay).stretch, 0.03f)
        }
    }

    @Test
    fun aTabBarsLens_drawnByAFinger_isWhereTheSystemsIs_andAsTall() {
        val seen = seenAlong(LensGive.TabBar) { time -> Finger.placeAt(time - FingerDelay) }

        DrawnMiddles.forEach { (time, middle) -> assertEquals("at $time ms", middle, Grip + seen.getValue(time).middle, 8f) }
        DrawnHeights.forEach { (time, height) -> assertEquals("at $time ms", height, seen.getValue(time).height, 0.07f) }
    }

    @Test
    fun aTabBarsLens_thatCrossesByItself_isWhereTheSystemsIs_andAsTall() {
        listOf(Crossing(95f, NextTabMiddles, NextTabHeights), Crossing(190f, FarTabMiddles, FarTabHeights)).forEach { crossing ->
            val seen = seenAlong(LensGive.TabBar, stiffFor = Rise) { time ->
                val turned = CrossingRate * (time - CrossingDelay).coerceAtLeast(0) / 1000f
                -crossing.distance * (1f + turned) * exp(-turned)
            }

            crossing.middles.forEach { (time, middle) -> assertEquals("${crossing.distance} at $time ms", middle, seen.getValue(time).middle, 7f) }
            crossing.heights.forEach { (time, height) -> assertEquals("${crossing.distance} at $time ms", height, seen.getValue(time).height, 0.08f) }
        }
    }

    @Test
    fun aLens_givesAlikeEitherWay() {
        val right = seenAlong(LensGive.TabBar) { it * 0.5f }.getValue(200)
        val left = seenAlong(LensGive.TabBar) { it * -0.5f }.getValue(200)

        assertTrue("it is longer as it sets off", right.stretch > 1.05f)
        assertEquals(right.stretch, left.stretch, 1e-4f)
        assertEquals(right.middle, -left.middle, 1e-2f)
    }

    @Test
    fun aLensThatTurnsRound_passesThroughItsShapeAtRest() {
        val seen = seenAlong(LensGive.TabBar) { time -> if (time < 300) time * 0.5f else 300f - time * 0.5f }

        val leaps = (1..1000).map { abs(seen.getValue(it).stretch - seen.getValue(it - 1).stretch) }

        assertTrue("it leapt by ${leaps.max()}", leaps.max() < 0.01f)
    }

    @Test
    fun aLens_isBackToItsShape_onceItHasStoodStill() {
        val body = ThrownBody(LensGive.Control)
        repeat(30) { body.follow(to = it * 8f, seconds = Frame) }
        assertFalse(body.isAtRest)

        repeat(300) { body.follow(to = 232f, seconds = Frame) }

        assertTrue(body.isAtRest)
        assertEquals(1f, body.stretch, 0.001f)
    }

    @Test
    fun aLens_isStretchedAsFar_whateverThePaceOfTheFrames() {
        fun stretched(frames: Int): Float = ThrownBody(LensGive.Control).apply { repeat(frames) { follow(to = 100f * (it + 1) / frames, seconds = 0.2f / frames) } }.stretch

        assertEquals(stretched(frames = 24), stretched(frames = 6), 0.01f)
    }

    private class Crossing(val distance: Float, val middles: List<Pair<Int, Float>>, val heights: List<Pair<Int, Float>>)

    /** A lens as it is seen: the place of its middle, in points, and how many times longer than at rest it is. */
    private class Seen(val middle: Float, val stretch: Float) {
        val height: Float
            get() = grownLens(PillSize, LensGrowth, grown = 1f, stretch).height / (PillSize.height + LensGrowth.height) / stretch
    }

    // The lens at every millisecond, as its place moves.
    private fun seenAlong(give: LensGive, stiffFor: Int = 0, place: (Int) -> Float): Map<Int, Seen> {
        val body = ThrownBody(give).apply { stand(place(0)) }
        return (0..1000).associateWith { time ->
            body.follow(place(time), seconds = 0.001f, isStiff = time < stiffFor)
            Seen(place(time) + body.shift * TabLensWidth, body.stretch)
        }
    }

    private fun List<Pair<Int, Float>>.placeAt(time: Int): Float {
        val next = indexOfFirst { it.first >= time }
        if (next <= 0) return if (next < 0) last().second else first().second
        val (from, to) = this[next - 1] to this[next]
        return from.second + (to.second - from.second) * (time - from.first) / (to.first - from.first)
    }

    private companion object {
        const val Frame = 1f / 60f
        const val LensWidth = 58f
        const val LensHeight = 37.3f

        // How much later its sizes were read than its places, in milliseconds.
        const val FilmDelay = 40
        const val TabLensWidth = 119f
        val PillSize = Size(103f, 54f)
        val LensGrowth = Size(16f, 16f)

        // The crossing's spring, in radians a second, and its delay, in milliseconds.
        const val CrossingRate = 20.94f
        const val CrossingDelay = 9

        // The milliseconds a lens takes to stand.
        const val Rise = 146

        // The milliseconds the film shows a finger late.
        const val FingerDelay = 21

        // How far from the finger the lens was taken, in points.
        const val Grip = 12.4f

        // The time in milliseconds, then the middle of the lens in points.
        val Way = listOf(
            0 to 179f, 96 to 187f, 112 to 200f, 146 to 212f, 179 to 231f, 212 to 246f, 246 to 261f, 279 to 272f, 312 to 273f, 396 to 274f, 800 to 274f,
        )

        // The time in milliseconds, then the size in points.
        val Shapes = listOf(
            Triple(212, 62f, 34f), Triple(246, 64f, 34f), Triple(279, 62f, 34f), Triple(346, 58f, 38f), Triple(396, 54f, 40f), Triple(446, 52f, 42f),
            Triple(496, 52f, 41f), Triple(554, 54f, 40f), Triple(604, 56f, 38f), Triple(654, 58f, 38f), Triple(787, 58f, 37f),
        )

        // A finger that draws a tab bar's lens: milliseconds, then points.
        val Finger = listOf(
            0 to 159f, 100 to 176.7f, 125 to 189f, 150 to 202.7f, 175 to 216.3f, 200 to 230.7f, 224 to 245f, 250 to 259.3f, 275 to 273.3f,
            300 to 287f, 325 to 300f, 349 to 311.7f, 374 to 322.3f, 399 to 330f,
        )

        // The middle of that lens, and how many times taller it stands.
        val DrawnMiddles = listOf(
            102 to 179.2f, 385 to 329.5f, 435 to 339.5f, 494 to 346.8f, 552 to 351.2f, 652 to 352f, 752 to 346.2f, 852 to 345f, 952 to 343f,
        )
        val DrawnHeights = listOf(
            160 to 0.904f, 419 to 0.959f, 477 to 1.041f, 535 to 1.124f, 619 to 1.165f, 719 to 1.124f, 819 to 1.055f, 919 to 1.014f,
        )

        // The same of a lens that crosses, counted from its tab.
        val NextTabMiddles = listOf(132 to -31f, 198 to -13f, 248 to -8f, 282 to -3f, 332 to -2f, 382 to -1f, 432 to 0f, 498 to 0f, 548 to -1f)

        // Read once the lens is a platter again.
        val NextTabHeights = listOf(483 to 1.141f, 533 to 1.122f, 600 to 1.085f)
        val FarTabMiddles = listOf(
            129 to -60.1f, 179 to -29.8f, 229 to -9.3f, 279 to 3.2f, 329 to 8.9f, 379 to 11.2f, 429 to 10.9f, 479 to 9.2f, 579 to 5.7f,
        )
        val FarTabHeights = listOf(446 to 1.233f, 512 to 1.196f, 612 to 1.104f)
    }
}
