package tv.quven.glass

import android.app.Application
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class MorphPlayerTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aMovementHeldBack_standsStillAtFirst_andThenPassesTheSamePoses() {
        val prompt = MorphPlayer().apply { settle(MorphPose.Open) }
        val held = MorphPlayer().apply { settle(MorphPose.Open) }
        lateinit var scope: CoroutineScope
        compose.mainClock.autoAdvance = false
        compose.setContent { scope = rememberCoroutineScope() }
        compose.runOnIdle {
            scope.launch { prompt.play(MorphScore.MenuClosing) }
            scope.launch { held.play(MorphScore.MenuClosing, delayMillis = 32) }
        }

        compose.mainClock.advanceTimeBy(32)
        assertEquals(MorphPose.Open, held.pose)
        assertTrue(prompt.pose.width < 1f)
        val passed = prompt.pose
        compose.mainClock.advanceTimeBy(32)
        assertEquals(passed.width, held.pose.width, 0.001f)
    }
}
