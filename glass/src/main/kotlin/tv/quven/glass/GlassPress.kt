package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The time the system takes to answer a finger on glass, in milliseconds. */
internal const val TouchAnswerMillis = 16

/** The length of the fade that stands in for a spring where motion is reduced. */
internal const val ReducedMotionFadeMillis = 160

/**
 * The springs a press rises and falls on: [rise] while a finger holds the surface, [fall] once it lifts, and a short fade
 * in place of either where motion is reduced.
 *
 * @property rise The spring a press rises on.
 * @property fall The spring a press falls back on.
 */
internal class PressSprings(val rise: AnimationSpec<Float>, val fall: AnimationSpec<Float>) {

    /**
     * Initializes a new instance whose press rises and falls on one spring.
     *
     * @param spring The spring a press rises and falls on.
     */
    constructor(spring: AnimationSpec<Float>) : this(spring, spring)

    /**
     * Returns the animation a press moves on.
     *
     * @param held Whether a finger holds the surface.
     * @param reduceMotion Whether motion is reduced.
     * @return The animation.
     */
    fun spec(held: Boolean, reduceMotion: Boolean): AnimationSpec<Float> = when {
        reduceMotion -> tween(ReducedMotionFadeMillis)
        held -> rise
        else -> fall
    }
}

/**
 * Represents the depth to which a surface is pressed, from 0 to 1: it rises on the material's spring while any press holds and
 * falls once the last one ends, with a short fade instead where motion is reduced.
 */
internal class GlassPress {

    private val press = TimedValue(0f)
    private var presses: Job? = null

    /** Gets or sets a value indicating whether the surface stands as at rest whatever presses it, as a control does once a panel opens from it. */
    var isLetGo: Boolean by mutableStateOf(false)

    /** Gets how far the surface is pressed, from 0 to 1. */
    val value: Float
        get() = if (isLetGo) 0f else press.value

    /**
     * Follows the presses of [source], replacing any source followed before.
     *
     * @param scope The scope the presses are collected in.
     * @param source The source of the presses, or `null` to follow none.
     * @param finger The finger the presses come from, which the rise and the fall are counted from, or `null` for the frames that draw them.
     * @param completesRise Whether a tap lifting before the press has risen still rises all the way before it falls, as
     * the system's glass lights fully under the briefest touch; `false` turns back at once, carried on by the motion.
     * @param spec Gets the animation the press rises on, given `true`, and falls on, given `false`.
     */
    fun follow(
        scope: CoroutineScope,
        source: InteractionSource?,
        finger: FingerTouch? = null,
        completesRise: Boolean = true,
        spec: (held: Boolean) -> AnimationSpec<Float>,
    ) {
        presses?.cancel()
        presses = source?.let {
            scope.launch {
                var held = 0
                it.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> held++
                        is PressInteraction.Release, is PressInteraction.Cancel -> held = max(0, held - 1)
                    }
                    val pressed = held > 0
                    val since = if (pressed) finger?.landedAt else finger?.leftAt
                    launch {
                        if (completesRise && !pressed && press.targetValue == 1f && press.value < 1f) press.animateTo(1f, spec(true))
                        press.animateTo(if (pressed) 1f else 0f, spec(pressed), since)
                    }
                }
            }
        }
    }

    /** Stops following presses. */
    fun stop() {
        presses?.cancel()
        presses = null
    }
}
