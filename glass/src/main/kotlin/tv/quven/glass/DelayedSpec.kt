package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedAnimationSpec

/**
 * Returns this animation set off [millis] later: until then the value stands where it starts.
 *
 * @param T The type of the value.
 * @receiver The animation.
 * @param millis The delay, in milliseconds.
 * @return The delayed animation.
 */
internal fun <T> AnimationSpec<T>.after(millis: Int): AnimationSpec<T> = DelayedSpec(this, millis * NanosPerMilli)

/**
 * An animation that sets off after a delay, which a spring has no way to ask for.
 *
 * @param T The type of the value.
 * @property spec The animation delayed.
 * @property delayNanos The delay, in nanoseconds.
 */
private class DelayedSpec<T>(private val spec: AnimationSpec<T>, private val delayNanos: Long) : AnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedAnimationSpec<V> =
        VectorizedDelayedSpec(spec.vectorize(converter), delayNanos)
}

/**
 * The [DelayedSpec] of a value taken apart into its dimensions.
 *
 * @param V The type of the vector.
 * @property spec The animation delayed.
 * @property delayNanos The delay, in nanoseconds.
 */
private class VectorizedDelayedSpec<V : AnimationVector>(
    private val spec: VectorizedAnimationSpec<V>,
    private val delayNanos: Long,
) : VectorizedAnimationSpec<V> {
    override val isInfinite: Boolean get() = spec.isInfinite

    override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
        delayNanos + spec.getDurationNanos(initialValue, targetValue, initialVelocity)

    override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        spec.getValueFromNanos(played(playTimeNanos), initialValue, targetValue, initialVelocity)

    override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        spec.getVelocityFromNanos(played(playTimeNanos), initialValue, targetValue, initialVelocity)

    private fun played(playTimeNanos: Long): Long = (playTimeNanos - delayNanos).coerceAtLeast(0L)
}
