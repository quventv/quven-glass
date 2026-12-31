package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * How far a picture of a page is blurred, and at which size.
 *
 * @property share Its size as a share of the page's.
 * @property sigma The standard deviation of its blur, in the page's pixels.
 */
internal data class Blur(val share: Float, val sigma: Float) {

    /**
     * Returns the blur that turns a picture blurred by [finer] into this one.
     *
     * @param finer What the picture holds already, no wider than this.
     * @return The standard deviation, in this one's own pixels.
     */
    fun spreadFrom(finer: Blur): Float = sqrt(sigma * sigma - finer.sigma * finer.sigma) * share

    /**
     * Returns a wider blur to be made of this one, at [Step] of its size, which holds all that is left in it.
     *
     * @param sigma The standard deviation to reach, in the page's pixels.
     * @return The blur.
     */
    fun widenedTo(sigma: Float): Blur = Blur(share * Step, sigma)

    companion object {
        /** Gets the page itself. */
        val None: Blur = Blur(1f, 0f)

        /** The size of a blur as a share of what it is made of. */
        const val Step: Float = 0.25f

        /**
         * The widest blur the system makes at the size it is asked for, in pixels. Past it the system shrinks the picture by itself, and each
         * version of Android puts it back a little out of place.
         */
        const val Widest: Float = 4f
    }
}

/**
 * A picture of a page blurred into a layer of its own.
 *
 * @param graphics The graphics context the layer is created in and released to.
 */
internal class BlurredPicture(private val graphics: GraphicsContext) {

    /** Gets the layer. */
    val layer: GraphicsLayer = graphics.createGraphicsLayer()

    /** Gets how far the picture is blurred, [Blur.None] until it is made. */
    var blur: Blur = Blur.None
        private set

    /**
     * Makes the picture of a page.
     *
     * @param page The page.
     * @param part What of it the picture shows, in the page's pixels.
     * @param blur How far to blur it, and at which size.
     * @param edge How the picture goes on past its bounds.
     */
    fun DrawScope.make(page: GraphicsLayer, part: Rect, blur: Blur, edge: TileMode) = make(page, Blur.None, part, blur, edge)

    /**
     * Makes the picture of one that is blurred less, for the cost of that one's few pixels.
     *
     * @param finer The picture to blur further.
     * @param part What of it this one shows, in its pixels.
     * @param blur How far to blur it, and at which size.
     * @param edge How the picture goes on past its bounds.
     */
    fun DrawScope.make(finer: BlurredPicture, part: Rect, blur: Blur, edge: TileMode) = make(finer.layer, finer.blur, part, blur, edge)

    private fun DrawScope.make(source: GraphicsLayer, held: Blur, part: Rect, blur: Blur, edge: TileMode) {
        val share = blur.share / held.share
        layer.record(IntSize(ceil(part.width * share).toInt(), ceil(part.height * share).toInt())) {
            scale(share, share, pivot = Offset.Zero) { translate(-part.left, -part.top) { drawLayer(source) } }
        }
        val spread = blur.spreadFrom(held)
        layer.renderEffect = if (softens(spread)) blurRadius(spread).let { BlurEffect(it, it, edge) } else null
        layer.clip = true
        this@BlurredPicture.blur = blur
    }

    /** Releases the layer. */
    fun release() = graphics.releaseGraphicsLayer(layer)
}

/** Gets all this layer shows, in its own pixels. */
internal val GraphicsLayer.whole: Rect
    get() = Rect(Offset.Zero, size.toSize())

/**
 * Returns whether a blur of [sigma] pixels is worth making: the least one softens an edge by one pixel, as the system's sharpest glass does.
 *
 * @param sigma The standard deviation, in pixels.
 * @return `true` where it changes the picture.
 */
internal fun softens(sigma: Float): Boolean = blurRadius(sigma) >= LeastRadius

/**
 * Returns the radius that gives a [BlurEffect] a Gaussian of [sigma] pixels, as Android turns a radius into one.
 *
 * @param sigma The standard deviation, in pixels.
 * @return The radius, or 0 where no radius gives so small a blur.
 */
internal fun blurRadius(sigma: Float): Float = ((sigma - SigmaBias) / SigmaPerRadius).coerceAtLeast(0f)

private const val SigmaPerRadius = 0.57735f
private const val SigmaBias = 0.5f
private const val LeastRadius = 0.1f
