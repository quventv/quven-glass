package tv.quven.glass

import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.IntSize

/**
 * The blurs of a layer that several parts of a screen share: the GPU blurs the source once for each frame in which it changes, and every part
 * draws its own.
 *
 * @param graphics The graphics context the layers are created in and released to.
 * @param source The layer they blur.
 */
internal class LayerBlurs(private val graphics: GraphicsContext, private val source: GraphicsLayer) {

    // By their standard deviations.
    private val blurs = mutableMapOf<Float, Kept>()

    private class Kept(val picture: BlurredPicture, var of: IntSize = IntSize.Zero)

    /**
     * Returns the blur of [sigma] pixels of the screen. It draws the source's layer, so it follows what the source records later by itself; a
     * new size or blur records it again.
     *
     * @param sigma The standard deviation of the blur, in the source's pixels.
     * @return The blur, or `null` while the source has recorded nothing.
     */
    fun DrawScope.blurredBy(sigma: Float): BlurredPicture? =
        kept(sigma, source) { make(source, source.whole, Blur(Blur.Step, sigma), TileMode.Clamp) }

    /**
     * Returns a far wider blur, of [sigma] pixels of the screen, made of one that is there already.
     *
     * @param finer The blur it widens.
     * @param sigma The standard deviation to reach, larger than that of [finer].
     * @return The blur, or `null` while the source has recorded nothing.
     */
    fun DrawScope.widened(finer: BlurredPicture, sigma: Float): BlurredPicture? =
        kept(sigma, finer.layer) { make(finer, finer.layer.whole, finer.blur.widenedTo(sigma), TileMode.Clamp) }

    // Makes the blur of [sigma] when what it is made [of] has a new size, and keeps it.
    private fun kept(sigma: Float, of: GraphicsLayer, make: BlurredPicture.() -> Unit): BlurredPicture? {
        if (of.size.width <= 0 || of.size.height <= 0) return null
        if (sigma !in blurs && blurs.size >= MostBlurs) release()
        val kept = blurs.getOrPut(sigma) { Kept(BlurredPicture(graphics)) }
        if (of.size != kept.of) {
            kept.of = of.size
            kept.picture.make()
        }
        return kept.picture
    }

    /** Releases the layers; a blur asked for later is recorded anew. */
    fun release() {
        blurs.values.forEach { it.picture.release() }
        blurs.clear()
    }

    private companion object {
        // More than any look of a scroll edge asks for.
        const val MostBlurs = 4
    }
}
