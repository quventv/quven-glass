package tv.quven.glass

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

/**
 * Represents how a pressed track leans towards the finger that is drawn along it: the whole of it follows the finger a little of the way, and lengthens
 * with it.
 *
 * @param press Reads how far the track is pressed, from 0 to 1.
 * @param drawn Reads how far the finger has been drawn, in pixels, back towards the start below 0.
 */
@Stable
internal class TrackLean(private val press: () -> Float, private val drawn: () -> Float) {

    /** Gets how far the track stands from its place, in pixels. */
    val shift: Float
        get() = press() * drawn() * Follows

    /**
     * Returns how many times longer than at rest the track stands.
     *
     * @param density The pixels of a dp.
     * @return The scale.
     */
    fun stretch(density: Float): Float = 1f + press() * abs(drawn()) / density * LengthensPerDp

    private companion object {
        // The share of the finger's way the track goes.
        const val Follows = 0.0111f

        // The share of its length a track gains for each dp.
        const val LengthensPerDp = 0.000026f
    }
}

/**
 * Leans a track as [lean] tells, its glass and what stands on it together.
 *
 * @param lean The lean.
 * @return The decorated modifier.
 */
internal fun Modifier.leaning(lean: TrackLean): Modifier = graphicsLayer {
    translationX = lean.shift
    scaleX = lean.stretch(density)
}
