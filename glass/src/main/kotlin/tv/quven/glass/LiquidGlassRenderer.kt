package tv.quven.glass

import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toRect
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/** Tells whether this device draws Liquid Glass. */
public object QuvenGlass {

    /**
     * Gets a value indicating whether this device draws Liquid Glass: Android 13 or later, where the glass program
     * builds. Elsewhere every surface draws the static material.
     */
    public val isLiquidSupported: Boolean by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && LiquidGlassProbe.builds()
    }
}

@RequiresApi(33)
private object LiquidGlassProbe {
    // A driver that cannot build the program draws the static material.
    fun builds(): Boolean = try {
        LiquidGlassShader.of(LiquidGlassForm.Joined)
        true
    } catch (refused: IllegalArgumentException) {
        Log.w(Tag, "The Liquid Glass program does not build here; drawing the static material.", refused)
        false
    } catch (missing: LinkageError) {
        Log.w(Tag, "The runtime offers no RuntimeShader; drawing the static material.", missing)
        false
    }

    private const val Tag = "QuvenGlass"
}

/**
 * Draws a set of glass surfaces over a backdrop: records the backdrop under them into a layer, blurred a little at
 * [QuvenGlassStyle.backdropScale] where the material's frost asks for it, lays the glow of what lies about them beside it, and
 * draws them together at full size through the Liquid Glass program, over a soft shadow; the outline, the bent edge and the rim
 * keep the screen's full resolution.
 *
 * @param graphics The graphics context the layers are created in and released to.
 */
@RequiresApi(33)
internal class LiquidGlassRenderer(private val graphics: GraphicsContext) {

    private val softened = BlurredPicture(graphics)
    private val glow = GlassGlow(graphics)
    private val layer: GraphicsLayer = graphics.createGraphicsLayer()
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShadowFill }
    private val shadowPath = Path()
    private val corners = FloatArray(8)

    /**
     * Draws [surfaces] over [source].
     *
     * @param surfaces The surfaces, in the coordinates of this scope; at least one.
     * @param style The material.
     * @param blend The distance over which two surfaces join, in pixels.
     * @param source The layer the backdrop's source records into.
     * @param sourceOffset The position of this scope's origin in the source.
     * @param seeThrough Whether the source's own alpha holds, letting what lies under the glass show where it is empty.
     * @param screen The screen it is drawn on.
     */
    fun DrawScope.drawGlass(
        surfaces: List<GlassSurface>,
        style: QuvenGlassStyle,
        blend: Float,
        source: GraphicsLayer,
        sourceOffset: Offset,
        seeThrough: Boolean = false,
        screen: GlassScreen = GlassScreen(),
    ) {
        val forms = surfaces.map(GlassSurface::form)
        // One blur serves the whole layer, set by its largest surface.
        val frost = style.frostFor(surfaces.maxOf(GlassSurface::restSide), this)
        val sigma = if (frost.glowsAlone) 0f else frost.sharpOn(this)
        val least = max(marginAround(style).toPx(), forms.maxOf { style.rim.outlook(it.rect.minDimension, this) } * MirrorFurthest)
        val outreach = forms.maxOf { style.lens.outreach(it.rect.minDimension) }
        val margin = if (style.blursWithin) 0f else max(glassMargin(forms, sigma * MarginPerSigma, style.zoom) + outreach, least)
        val region = glassRegion(forms, margin)
        val regionOrigin = Offset(region.left.toFloat(), region.top.toFloat())
        val origin = sourceOffset + regionOrigin
        val blurs = softens(sigma)
        // A narrow blur is lost at half the size.
        val share = if (sigma * style.backdropScale < FineSigma) 1f else style.backdropScale.coerceIn(MinBackdropScale, 1f)
        if (blurs) softened.run { make(source, Rect(origin, region.size.toSize()), Blur(share, sigma), if (style.blursWithin) TileMode.Mirror else TileMode.Clamp) }
        val about = glassRegion(forms, frost.around.toPx()).toRect().translate(sourceOffset)
        val light = if (frost.glows && !style.blursWithin) glow.run { recordLight(source, about, origin, frost, style.far) } else null
        val aura = record(region.size, light) {
            val page: DrawScope.() -> Unit = { translate(-origin.x, -origin.y) { drawLayer(source) } }
            if (blurs) softened.run { drawBack() } else page()
            if (blurs && frost.bare > 0f) faded(frost.bare, page)
        }
        val local = surfaces.map { surface ->
            surface.copy(
                form = surface.form.translate(-regionOrigin),
                pill = surface.pill?.translate(-regionOrigin),
                touch = surface.touch.translate(-regionOrigin),
            )
        }
        val shader = LiquidGlassShader.of(LiquidGlassShader.formFor(surfaces, style, seeThrough))
        layer.renderEffect = shader.effect(local, style, blend, this, aura, seeThrough, screen).asComposeRenderEffect()
        // Clipped, the program runs over the region alone.
        layer.clip = true
        layer.topLeft = IntOffset(region.left, region.top)
        drawShadows(surfaces, style, outsideOnly = seeThrough)
        drawLayer(layer)
    }

    /** Draws the glass again as [drawGlass] last drew it, without its shadows. */
    fun DrawScope.drawAgain() = drawLayer(layer)

    /** Releases the layers; the renderer draws nothing afterwards. */
    fun release() {
        graphics.releaseGraphicsLayer(layer)
        softened.release()
        glow.release()
    }

    // Records the region and, beside it, its blurs in one layer.
    private fun DrawScope.record(size: IntSize, light: GlassLight?, picture: DrawScope.() -> Unit): GlassAura {
        val aura = light?.shelvedFrom(size.width + ShelfGap, ShelfGap) ?: GlassAura.None
        layer.record(IntSize(maxOf(size.width, aura.extent.width.toInt()), maxOf(size.height, aura.extent.height.toInt()))) {
            clipRect(right = size.width.toFloat(), bottom = size.height.toFloat(), block = picture)
            light?.run { draw(aura) }
        }
        return aura
    }

    private fun DrawScope.faded(opacity: Float, picture: DrawScope.() -> Unit) = drawIntoCanvas { canvas ->
        canvas.nativeCanvas.saveLayerAlpha(0f, 0f, size.width, size.height, (opacity * 255f).roundToInt())
        picture()
        canvas.restore()
    }

    // The shadow is clipped out of see-through glass.
    private fun DrawScope.drawShadows(surfaces: List<GlassSurface>, style: QuvenGlassStyle, outsideOnly: Boolean) {
        if (style.shadowRadius.value <= 0f || style.shadow.alpha <= 0f) return
        drawIntoCanvas { canvas ->
            for (surface in surfaces) {
                val form = surface.form
                val thickness = shadowShare(form.rect.minDimension, style)
                val radius = style.shadowRadius.toPx() * lerp(ThinShadowRadius, 1f, thickness)
                shadowPaint.setShadowLayer(radius, 0f, radius * ShadowDrop, style.shadow.copy(alpha = style.shadow.alpha * lerp(ThinShadow, 1f, thickness)).toArgb())
                corners[0] = form.topLeft
                corners[1] = form.topLeft
                corners[2] = form.topRight
                corners[3] = form.topRight
                corners[4] = form.bottomRight
                corners[5] = form.bottomRight
                corners[6] = form.bottomLeft
                corners[7] = form.bottomLeft
                shadowPath.rewind()
                shadowPath.addRoundRect(form.rect.left, form.rect.top, form.rect.right, form.rect.bottom, corners, Path.Direction.CW)
                val native = canvas.nativeCanvas
                if (outsideOnly) {
                    native.save()
                    native.clipOutPath(shadowPath)
                }
                native.drawPath(shadowPath, shadowPaint)
                if (outsideOnly) native.restore()
            }
        }
    }

    private fun Density.shadowShare(shorterSide: Float, style: QuvenGlassStyle): Float {
        val thin = style.thinSize.toPx()
        return ((shorterSide - thin) / (style.largeFrostSize.toPx() - thin).coerceAtLeast(1f)).coerceIn(0f, 1f)
    }

    // The margin of what the glass draws outside its outline.
    private fun marginAround(style: QuvenGlassStyle): Dp = if (style.rimShade > 0f) ShadeReach else LeastMargin

    private companion object {
        // The shape is transparent: only its shadow layer shows.
        const val ShadowFill = 0x01000000
        const val ShadowDrop = 0.33f

        // The gap between the picture and its blurs, in pixels.
        const val ShelfGap = 4f

        // The shadow of thin glass, as shares of large glass's.
        const val ThinShadow = 0.12f
        const val ThinShadowRadius = 0.37f
        val LeastMargin = 4.dp

        // The reach of the shade under a lens.
        val ShadeReach = 17.dp
        const val FineSigma = 4f

        const val MinBackdropScale = 0.25f

        // The margin of a frost in standard deviations, which [glassMargin] doubles.
        const val MarginPerSigma = 1.25f
    }
}
