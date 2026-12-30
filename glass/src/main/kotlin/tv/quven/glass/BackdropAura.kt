package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * The blurs of a backdrop its glass shares, each a quarter of its size: the GPU blurs the source once for each frame in which it
 * changes, and every glass over it draws its own part, where each would otherwise blur a wide margin about itself again.
 *
 * @param graphics The graphics context the layer is created in and released to.
 * @param source The layer the backdrop's source records into.
 */
internal class BackdropAura(private val graphics: GraphicsContext, private val source: GraphicsLayer) {

    // By their standard deviations: every material of the library asks for the same one.
    private val blurs = mutableMapOf<Float, Blur>()

    private class Blur(val layer: GraphicsLayer, var size: IntSize = IntSize.Zero)

    /**
     * Returns the blur of [sigma] pixels of the screen, [Scale] of the source's size. It draws the source's layer, so it follows
     * what the source records later by itself; a new size or blur records it again.
     *
     * @param sigma The standard deviation of the blur, in the source's pixels.
     * @return The layer, or `null` while the source has recorded nothing.
     */
    fun DrawScope.blurredBy(sigma: Float): GraphicsLayer? = blurred(source, sigma, sigma * Scale)

    /**
     * Returns a far wider blur, of [sigma] pixels of the screen, [Scale] of the size of [glow]. It is made of a blur that is there
     * already, which holds nothing finer than its own pixels, so it costs a sixteenth of one made of the source.
     *
     * @param glow The blur it widens.
     * @param held The standard deviation [glow] has, in the source's pixels.
     * @param sigma The standard deviation to reach, larger than [held].
     * @return The layer, or `null` while the source has recorded nothing.
     */
    fun DrawScope.widened(glow: GraphicsLayer, held: Float, sigma: Float): GraphicsLayer? =
        blurred(glow, sigma, sqrt(sigma * sigma - held * held) * Scale * Scale)

    // Blurs [of] at [Scale] of its size by [spread] of its own pixels there, and keeps it for the blur of [sigma].
    private fun DrawScope.blurred(of: GraphicsLayer, sigma: Float, spread: Float): GraphicsLayer? {
        val size = of.size
        if (size.width <= 0 || size.height <= 0) return null
        if (sigma !in blurs && blurs.size >= MostBlurs) release()
        val blur = blurs.getOrPut(sigma) { Blur(graphics.createGraphicsLayer()) }
        val layer = blur.layer
        if (size != blur.size) {
            blur.size = size
            layer.record(IntSize(ceil(size.width * Scale).toInt(), ceil(size.height * Scale).toInt())) {
                scale(Scale, Scale, pivot = Offset.Zero) { drawLayer(of) }
            }
            val radius = blurRadius(spread)
            layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            layer.clip = true
        }
        return layer
    }

    /** Releases the layers; a blur asked for later is recorded anew. */
    fun release() {
        blurs.values.forEach { graphics.releaseGraphicsLayer(it.layer) }
        blurs.clear()
    }

    companion object {
        /** The size of a blur as a share of what it is made of. */
        const val Scale: Float = 0.25f

        // The glow, its haze, and what a material whose blur is its own asks for.
        private const val MostBlurs = 4
    }
}
