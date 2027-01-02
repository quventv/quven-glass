package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class FingerPathTest {

    private val path = FingerPath()

    private fun follow(every: Long = 8, until: Long = 80, place: (Long) -> Float) = (0..until step every).forEach { path.add(it, place(it)) }

    @Test
    fun aFingerAtOneSpeed_isAsFarOnAsItsSpeedTakesIt() {
        follow { it * 0.5f }

        assertEquals(17.5f, path.onward(35f), 0.01f)
    }

    @Test
    fun aFingerThatSlowsDown_isOnWhereItWillBe_onEitherWay() {
        // It stops at 100 ms, 20 ms after it was last seen.
        listOf(1f, -1f).forEach { way ->
            val finger = FingerPath()
            fun at(millis: Float) = way * (millis - millis * millis / 200f)
            (0..80 step 8).forEach { finger.add(it.toLong(), at(it.toFloat())) }

            assertEquals(at(90f) - at(80f), finger.onward(10f), 0.01f)
            assertEquals("no further than where it stops", at(100f) - at(80f), finger.onward(35f), 0.01f)
        }
    }

    @Test
    fun aFingerThatGainsSpeed_isNotCountedOnToGainMore() {
        follow { it * it / 160f }

        // Its speed over the last half of the stretch.
        assertEquals(0.85f * 35f, path.onward(35f), 0.01f)
    }

    @Test
    fun aFingerSeenLessOften_isReadTheSame() {
        follow(every = 16) { it * 0.5f }

        assertEquals(17.5f, path.onward(35f), 0.01f)
    }

    @Test
    fun aFingerAtRest_orNotSeenToMove_goesNowhere() {
        assertEquals(0f, path.onward(35f), 0f)
        path.add(0, 10f)
        assertEquals(0f, path.onward(35f), 0f)

        follow { it * 0.5f }
        path.add(300, 40.01f)

        assertEquals(0f, path.onward(35f), 0.02f)
    }
}
