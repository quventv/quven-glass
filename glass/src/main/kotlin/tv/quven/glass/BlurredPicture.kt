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
import androidx.compose.ui.layout.ScaleFactor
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

    /**
     * Returns the blurs that lead from this one to one of [sigma], each made of the one before it: one where the system makes it as it is asked, or
     * as many as leave none wider than [Widest].
     *
     * @param sigma The standard deviation to reach, in the page's pixels.
     * @return The blurs, the one of [sigma] last.
     */
    fun stepsTo(sigma: Float): List<Blur> {
        val last = widenedTo(sigma)
        if (last.spreadFrom(this) <= Widest) return listOf(last)
        val most = Widest / last.share
        val first = widenedTo(minOf(this.sigma + (sigma - this.sigma) * FirstStep, sqrt(this.sigma * this.sigma + most * most)))
        return listOf(first) + first.stepsTo(sigma)
    }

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

        // How much of the way the first of several blurs goes: enough to leave nothing finer than the next one's pixels.
        private const val FirstStep = 0.25f
    }
}

/**
 * A picture of a page blurred into a layer of its own. It shows whole all it is made of, whatever its size comes to in pixels: one that ended short
 * of it would leave a seam in what it is laid over.
 *
 * @param graphics The graphics context the layer is created in and released to.
 */
internal class BlurredPicture(private val graphics: GraphicsContext) {

    /** Gets the layer. */
    val layer: GraphicsLayer = graphics.createGraphicsLayer()

    /** Gets how far the picture is blurred, [Blur.None] until it is made. */
    var blur: Blur = Blur.None
        private set

    /** Gets how many of its pixels make one of the page's across and down, [Blur.share] to the nearest whole pixel of its size. */
    var scale: ScaleFactor = Unscaled
        private set

    /**
     * Makes the picture of a page.
     *
     * @param page The page.
     * @param part What of it the picture shows, in the page's pixels.
     * @param blur How far to blur it, and at which size.
     * @param edge How the picture goes on past its bounds.
     */
    fun DrawScope.make(page: GraphicsLayer, part: Rect, blur: Blur, edge: TileMode) = make(page, Blur.None, Unscaled, part, blur, edge)

    /**
     * Makes the picture of one that is blurred less, for the cost of that one's few pixels.
     *
     * @param finer The picture to blur further.
     * @param blur How far to blur it, and at which size.
     * @param edge How the picture goes on past its bounds.
     */
    fun DrawScope.make(finer: BlurredPicture, blur: Blur, edge: TileMode) =
        make(finer.layer, finer.blur, finer.scale, Rect(Offset.Zero, finer.layer.size.toSize()), blur, edge)

    private fun DrawScope.make(source: GraphicsLayer, held: Blur, heldScale: ScaleFactor, part: Rect, blur: Blur, edge: TileMode) {
        val share = blur.share / held.share
        val size = IntSize(ceil(part.width * share).toInt(), ceil(part.height * share).toInt())
        val across = size.width / part.width
        val down = size.height / part.height
        layer.record(size) { scale(across, down, pivot = Offset.Zero) { translate(-part.left, -part.top) { drawLayer(source) } } }
        val spread = blur.spreadFrom(held)
        layer.renderEffect = if (softens(spread)) blurRadius(spread).let { BlurEffect(it, it, edge) } else null
        layer.clip = true
        // Whoever laid it over another thinned it: a step of a taller blur, as a menu's is once it has grown, has to be whole again.
        layer.alpha = 1f
        this@BlurredPicture.blur = blur
        scale = ScaleFactor(heldScale.scaleX * across, heldScale.scaleY * down)
    }

    /**
     * Draws the picture at the size of the page, or of a picture of it.
     *
     * @param onto How many pixels of what it is drawn on make one of the page's.
     */
    fun DrawScope.drawBack(onto: ScaleFactor = Unscaled) =
        scale(onto.scaleX / scale.scaleX, onto.scaleY / scale.scaleY, pivot = Offset.Zero) { drawLayer(layer) }

    /** Releases the layer. */
    fun release() = graphics.releaseGraphicsLayer(layer)

    private companion object {
        val Unscaled = ScaleFactor(1f, 1f)
    }
}

/**
 * A blur made in steps, each a picture of the one before it, all mirrored past their bounds.
 *
 * @param graphics The graphics context the layers are created in and released to.
 */
internal class BlurLadder(private val graphics: GraphicsContext) {

    private val steps = mutableListOf<BlurredPicture>()

    /**
     * Makes the blur of a page.
     *
     * @param page The page.
     * @param part What of it the blur shows, in the page's pixels.
     * @param blurs The steps, as [Blur.stepsTo] gives them.
     * @return The last of them.
     */
    fun DrawScope.climb(page: GraphicsLayer, part: Rect, blurs: List<Blur>): BlurredPicture =
        climb(blurs) { make(page, part, it, TileMode.Mirror) }

    /**
     * Makes the blur of a picture that is blurred less.
     *
     * @param finer The picture.
     * @param blurs The steps, as [Blur.stepsTo] gives them.
     * @return The last of them.
     */
    fun DrawScope.climb(finer: BlurredPicture, blurs: List<Blur>): BlurredPicture = climb(blurs) { make(finer, it, TileMode.Mirror) }

    private fun DrawScope.climb(blurs: List<Blur>, first: BlurredPicture.(Blur) -> Unit): BlurredPicture {
        while (steps.size < blurs.size) steps += BlurredPicture(graphics)
        steps[0].first(blurs[0])
        for (index in 1..blurs.lastIndex) steps[index].run { make(steps[index - 1], blurs[index], TileMode.Mirror) }
        return steps[blurs.lastIndex]
    }

    /** Releases the layers. */
    fun release() = steps.forEach(BlurredPicture::release)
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
