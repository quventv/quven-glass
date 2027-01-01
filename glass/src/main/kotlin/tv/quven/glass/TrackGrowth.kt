package tv.quven.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize

/**
 * Applies a scale about a point to what this node draws.
 *
 * @param times Reads how many times larger it stands.
 * @param about Reads the point, in pixels in this node's coordinates.
 * @return The decorated modifier.
 */
internal fun Modifier.scaledAbout(times: () -> Float, about: Density.() -> Offset): Modifier = drawWithContent {
    scale(times(), about()) { this@drawWithContent.drawContent() }
}

/**
 * Represents the growth of a pressed track about its middle, everything on it alike.
 *
 * @property span The room its options take together.
 * @property scale Reads how many times larger than at rest it stands.
 */
internal class TrackGrowth(private val span: DpSize, private val scale: () -> Float) {

    /** Gets a value indicating whether the track stands at another size than at rest. */
    val isGrown: Boolean
        get() = scale() != 1f

    /** Gets the modifier that grows what the track holds with it. */
    val modifier: Modifier = Modifier.scaledAbout(scale) { middle(this) }

    private fun middle(density: Density): Offset = with(density) { Offset(span.width.toPx() / 2f, span.height.toPx() / 2f) }

    /**
     * Returns where an outline among the options stands once the track has grown.
     *
     * @param rest The outline at rest, in pixels from the first option's start.
     * @param density The density it is measured in.
     * @return The outline grown.
     */
    fun carried(rest: RoundRect, density: Density): RoundRect {
        val middle = middle(density)
        val times = scale()
        val bounds = rest.boundingRect
        return RoundRect(Rect(middle + (bounds.topLeft - middle) * times, middle + (bounds.bottomRight - middle) * times), rest.topLeftCornerRadius * times)
    }
}

/**
 * Remembers how a track grows under a press, its glass and what stands on it by one scale.
 *
 * @param span The room its options take together.
 * @param inset The room between the options and the track's edge.
 * @param material The track's glass, which tells how far its longer side grows once fully pressed.
 * @param lift Reads how far it is pressed.
 * @return The growth.
 */
@Composable
internal fun rememberTrackGrowth(span: DpSize, inset: Dp, material: QuvenGlassStyle, lift: GlassLiftSource): TrackGrowth =
    remember(span, inset, material, lift) {
        val track = DpSize(span.width + inset * 2, span.height + inset * 2)
        val expansion = material.pressExpansionOn(track)
        TrackGrowth(span) { pressScale(lift.lift(), expansion.value, maxOf(track.width, track.height).value) }
    }
