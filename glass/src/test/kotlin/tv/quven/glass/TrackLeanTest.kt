package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackLeanTest {

    private var press = 1f
    private var drawn = 0f
    private val lean = TrackLean({ press }, { drawn })

    @Test
    fun aTrackPressedWithoutADrag_standsInItsPlace() {
        assertEquals(0f, lean.shift, 0f)
        assertEquals(1f, lean.stretch(density = 3f), 0f)
    }

    @Test
    fun aTrackUnderADrag_followsTheFingerEitherWay_andLengthensAlike() {
        drawn = 171f
        val forth = lean.shift
        val long = lean.stretch(density = 1f)
        drawn = -171f

        assertEquals(1.9f, forth, 0.01f)
        assertEquals(-forth, lean.shift, 0f)
        assertEquals(1.0044f, long, 0.0001f)
        assertEquals(long, lean.stretch(density = 1f), 0f)
    }

    @Test
    fun aTrackLetGo_comesBackAsItsPressFalls() {
        drawn = 100f
        val held = lean.shift
        press = 0.5f

        assertEquals(held / 2f, lean.shift, 0.001f)
        press = 0f
        assertEquals(0f, lean.shift, 0f)
    }
}
