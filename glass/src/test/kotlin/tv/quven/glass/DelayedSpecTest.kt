package tv.quven.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import org.junit.Assert.assertEquals
import org.junit.Test

class DelayedSpecTest {
    @Test
    fun aDelayedAnimation_standsWhereItStarts_thenPlaysWhole() {
        val delayed = TargetBasedAnimation(tween<Float>(Duration, easing = LinearEasing).after(Delay), Float.VectorConverter, 2f, 4f)

        assertEquals(2f, delayed.getValueFromNanos(0L), 0f)
        assertEquals(2f, delayed.getValueFromNanos(Delay * NanosPerMilli), 0f)
        assertEquals(3f, delayed.getValueFromNanos((Delay + Duration / 2) * NanosPerMilli), 1e-4f)
        assertEquals((Delay + Duration) * NanosPerMilli, delayed.durationNanos)
    }

    @Test
    fun aDelayedSpring_isTheSpring_thatMuchLater() {
        val spring = TargetBasedAnimation(spring<Float>(0.5f, 400f), Float.VectorConverter, 0f, 1f)
        val delayed = TargetBasedAnimation(spring<Float>(0.5f, 400f).after(Delay), Float.VectorConverter, 0f, 1f)

        for (millis in 0L..400L step 40L) {
            assertEquals(spring.getValueFromNanos(millis * NanosPerMilli), delayed.getValueFromNanos((millis + Delay) * NanosPerMilli), 1e-6f)
        }
        assertEquals(spring.durationNanos + Delay * NanosPerMilli, delayed.durationNanos)
    }

    private companion object {
        const val Delay = 30
        const val Duration = 100
    }
}
