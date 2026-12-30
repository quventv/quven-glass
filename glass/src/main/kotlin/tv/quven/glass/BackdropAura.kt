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
    fun DrawScope.blurredBy(sigma: Float): GraphicsLayer? {
        val size = source.size
        if (size.width <= 0 || size.height <= 0) return null
        if (sigma !in blurs && blurs.size >= MostBlurs) release()
        val blur = blurs.getOrPut(sigma) { Blur(graphics.createGraphicsLayer()) }
        val layer = blur.layer
        if (size != blur.size) {
            blur.size = size
            layer.record(IntSize(ceil(size.width * Scale).toInt(), ceil(size.height * Scale).toInt())) {
                scale(Scale, Scale, pivot = Offset.Zero) { drawLayer(source) }
            }
            val radius = blurRadius(sigma * Scale)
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
        /** The size of the blur as a share of the source's. */
        const val Scale: Float = 0.25f

        // More than one comes only from a material whose blur is its own.
        private const val MostBlurs = 3
    }
}
