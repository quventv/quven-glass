package tv.quven.glass

import android.os.SystemClock
import androidx.compose.animation.core.tween
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps a surface's [QuvenGlassAppearance] in step with the brightness of the backdrop under and around it, which turns
 * thin glass light where the material adapts.
 *
 * @param brightness Reads the backdrop's brightness, from 0 to 1, or `null` while there is none to read.
 * @param canTurn Reads whether the surface may turn light.
 * @param isShown Reads whether the surface's window is in view; out of view, nothing is sampled.
 * @param now Reads the time, in milliseconds.
 */
internal class GlassAppearanceTracker(
    private val brightness: suspend () -> Float?,
    private val canTurn: () -> Boolean = { true },
    private val isShown: () -> Boolean = { true },
    private val now: () -> Long = SystemClock::uptimeMillis,
) {

    private val filter = GlassBrightnessFilter()
    private var sampling: Job? = null

    /**
     * Starts sampling the backdrop.
     *
     * @param scope The scope the samples are taken and the turns animated in.
     * @param appearance Reads the appearance to keep in step.
     * @param adaptation Reads the thresholds and times, or `null` for glass that never turns light.
     */
    fun start(
        scope: CoroutineScope,
        appearance: () -> QuvenGlassAppearance,
        adaptation: () -> QuvenGlassAdaptation?,
    ) {
        sampling?.cancel()
        sampling = scope.launch {
            var last = now()
            while (isActive) {
                delay(SampleMillis)
                val time = now()
                if (!isShown()) {
                    last = time
                    continue
                }
                val thresholds = adaptation()
                val reading = if (thresholds != null && canTurn()) brightness() else null
                val turned = if (thresholds == null || reading == null) filter.reset() else filter.take(reading, time - last, thresholds)
                if (turned) {
                    val target = if (filter.isLight) 1f else 0f
                    launch { appearance().turn.animateTo(target, tween(thresholds?.turnMillis ?: DarkeningMillis)) }
                }
                last = time
            }
        }
    }

    /** Stops sampling. */
    fun stop() {
        sampling?.cancel()
        sampling = null
    }

    private companion object {
        const val SampleMillis = 500L


        // The turn back to dark of glass whose material stops adapting.
        const val DarkeningMillis = 300
    }
}
