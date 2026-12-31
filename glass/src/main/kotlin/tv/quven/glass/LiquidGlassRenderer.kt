package tv.quven.glass

import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Paint as LayerPaint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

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
    // A driver or runtime that cannot build the program draws the static material rather than failing.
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
 * [QuvenGlassStyle.backdropScale] where the material's frost asks for it, lays their part of the backdrop's aura beside it, and
 * draws them together at full size through the Liquid Glass program, over a soft shadow; the outline, the bent edge and the rim
 * keep the screen's full resolution.
 *
 * @param graphics The graphics context the layers are created in and released to.
 */
@RequiresApi(33)
internal class LiquidGlassRenderer(private val graphics: GraphicsContext) {

    private val softened: GraphicsLayer = graphics.createGraphicsLayer()
    private val layer: GraphicsLayer = graphics.createGraphicsLayer()
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShadowFill }
    private val shadowPath = Path()
    private val fade = LayerPaint()
    private val corners = FloatArray(8)

    /**
     * Draws [surfaces] over [source].
     *
     * @param surfaces The surfaces, in the coordinates of this scope; at least one.
     * @param style The material.
     * @param blend The distance over which two surfaces join, in pixels.
     * @param source The layer the backdrop's source records into.
     * @param aura The wide blur of the source, or `null` for none.
     * @param sourceOffset The position of this scope's origin in the source.
     * @param seeThrough Whether the source's own alpha holds, letting what lies under the glass show where it is empty.
     */
    fun DrawScope.drawGlass(
        surfaces: List<GlassSurface>,
        style: QuvenGlassStyle,
        blend: Float,
        source: GraphicsLayer,
        aura: BackdropAura?,
        sourceOffset: Offset,
        seeThrough: Boolean = false,
    ) {
        val forms = surfaces.map(GlassSurface::form)
        // One blur serves the whole layer, so the largest surface sets it, as a panel morphing from a control frosts over.
        val frost = style.frostFor(surfaces.maxOf(GlassSurface::restSide), this)
        val sigma = if (frost.glowsAlone) 0f else frost.sharp.toPx()
        val least = marginAround(style)
        val outreach = forms.maxOf { style.lens.outreach(it.rect.minDimension) }
        val margin = if (style.blursWithin) 0f else max(glassMargin(forms, sigma * MarginPerSigma, style.zoom) + outreach, least.toPx())
        val region = glassRegion(forms, margin)
        val regionOrigin = Offset(region.left.toFloat(), region.top.toFloat())
        val origin = sourceOffset + regionOrigin
        val blurs = blurRadius(sigma) >= MinBlur
        // A blur of a pixel or two is lost at half the size, so nearly clear glass is blurred at the screen's own.
        val share = if (sigma * style.backdropScale < FineSigma) 1f else style.backdropScale.coerceIn(MinBackdropScale, 1f)
        if (blurs) recordSoftened(source, origin, region.size, share, sigma, if (style.blursWithin) TileMode.Mirror else TileMode.Clamp)
        val glow = aura.takeIf { frost.glows && !style.blursWithin }?.let { auraOf(it, frost, origin, region.size) }
        val beside = record(region.size, glow) {
            if (blurs) scale(1f / share, 1f / share, pivot = Offset.Zero) { drawLayer(softened) } else translate(-origin.x, -origin.y) { drawLayer(source) }
        }
        val local = surfaces.map { surface ->
            surface.copy(
                form = surface.form.translate(-regionOrigin),
                pill = surface.pill?.translate(-regionOrigin),
                touch = surface.touch.translate(-regionOrigin),
            )
        }
        val shader = LiquidGlassShader.of(LiquidGlassShader.formFor(surfaces, style, seeThrough))
        layer.renderEffect = shader.effect(local, style, blend, this, beside, seeThrough).asComposeRenderEffect()
        // The program's output is unbounded; clipped, it runs over the region alone rather than the whole window.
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
        graphics.releaseGraphicsLayer(softened)
    }

    // The part of the backdrop's shared blurs that lies under a region of [size] pixels at [origin].
    private fun DrawScope.auraOf(aura: BackdropAura, frost: QuvenGlassFrost, origin: Offset, size: IntSize): AuraPart? = with(aura) {
        val glowing = blurredBy(frost.wide.toPx()) ?: return null
        val hazy = if (frost.haze > 0f) widened(glowing, frost.wide.toPx(), HazeSigma.toPx()) else null
        val under = auraUnder(origin, size, glowing.size) ?: return null
        AuraPart(glowing, hazy, under, origin * BackdropAura.Scale - under.topLeft.toOffset(), frost)
    }

    // Records the picture under a region and, to its right with a gap between them, its aura: the program reads one layer.
    private fun DrawScope.record(size: IntSize, aura: AuraPart?, picture: DrawScope.() -> Unit): GlassAura {
        val shelf = Offset(size.width + AuraGap, 0f)
        val beside = if (aura == null) GlassAura.None else GlassAura(shelf + aura.start, Rect(shelf, aura.under.size.toSize()), BackdropAura.Scale, aura.frost.share)
        layer.record(IntSize(max(size.width, beside.bounds.right.toInt()), max(size.height, beside.bounds.bottom.toInt()))) {
            clipRect(right = size.width.toFloat(), bottom = size.height.toFloat(), block = picture)
            if (aura != null) {
                clipRect(beside.bounds.left, 0f, beside.bounds.right, beside.bounds.bottom) {
                    translate(shelf.x - aura.under.left, -aura.under.top.toFloat()) {
                        drawLayer(aura.glow)
                        aura.haze?.let { scale(1f / BackdropAura.Scale, 1f / BackdropAura.Scale, pivot = Offset.Zero) { drawFaded(it, aura.frost.haze) } }
                    }
                }
            }
        }
        return beside
    }

    /**
     * The part of a backdrop's shared blurs a glass stands over.
     *
     * @property glow The blur every glass shares.
     * @property haze The far wider one large glass mixes in, or `null` for none.
     * @property under The part, in the blurs' own whole pixels.
     * @property start Where the picture's origin falls in the part.
     * @property frost How the glass blurs.
     */
    private class AuraPart(val glow: GraphicsLayer, val haze: GraphicsLayer?, val under: IntRect, val start: Offset, val frost: QuvenGlassFrost)

    // Draws a layer every glass shares at an opacity of this glass alone.
    private fun DrawScope.drawFaded(shared: GraphicsLayer, alpha: Float) = drawIntoCanvas { canvas ->
        fade.alpha = alpha
        canvas.saveLayer(Rect(Offset.Zero, shared.size.toSize()), fade)
        drawLayer(shared)
        canvas.restore()
    }

    // Records what the source shows from [origin], at [share] of its size, blurred by [sigma] pixels of the screen, and continued
    // past its bounds as [edge] says.
    private fun DrawScope.recordSoftened(source: GraphicsLayer, origin: Offset, size: IntSize, share: Float, sigma: Float, edge: TileMode) {
        softened.record(IntSize(ceil(size.width * share).toInt(), ceil(size.height * share).toInt())) {
            scale(share, share, pivot = Offset.Zero) { translate(-origin.x, -origin.y) { drawLayer(source) } }
        }
        val radius = blurRadius(sigma * share)
        softened.renderEffect = if (radius < MinBlur) null else BlurEffect(radius, radius, edge)
        softened.clip = true
    }

    // The part of the aura under the region of [size] pixels at [origin], in the aura's own whole pixels.
    private fun auraUnder(origin: Offset, size: IntSize, aura: IntSize): IntRect? {
        val from = origin * BackdropAura.Scale
        val to = from + Offset(size.width.toFloat(), size.height.toFloat()) * BackdropAura.Scale
        val part = IntRect(floor(from.x).toInt() - 1, floor(from.y).toInt() - 1, ceil(to.x).toInt() + 1, ceil(to.y).toInt() + 1)
        return part.intersect(IntRect(IntOffset.Zero, aura)).takeIf { it.width > 0 && it.height > 0 }
    }

    // Glass that lets the page show through it casts its shadow only outside itself, or the page would darken under it.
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

    // What the glass reads or draws beyond its outline, whatever its size: a rim that mirrors reads the page there, a lens casts its shade on it.
    private fun marginAround(style: QuvenGlassStyle): Dp =
        maxOf(LeastMargin, if (style.rim.mirrors > 0f) MirrorMargin else 0.dp, if (style.rimShade > 0f) ShadeReach else 0.dp)

    private companion object {
        // The shape under the glass is all but transparent: only its shadow layer shows.
        const val ShadowFill = 0x01000000
        const val ShadowDrop = 0.33f
        const val AuraGap = 4f

        // The shadow of thin glass, as shares of the depth and the radius of large glass's.
        const val ThinShadow = 0.12f
        const val ThinShadowRadius = 0.37f
        val LeastMargin = 4.dp

        // How far below a lens the shade of its rim is still seen.
        val ShadeReach = 17.dp
        const val FineSigma = 4f

        // The least radius worth a blur: it softens an edge by one pixel, as the system's sharpest glass does.
        const val MinBlur = 0.1f
        const val MinBackdropScale = 0.25f

        // The margin a frost reads beyond the glass, in standard deviations; [glassMargin] doubles it.
        const val MarginPerSigma = 1.25f
    }
}

/**
 * Returns the radius that gives a [BlurEffect] a Gaussian of [sigma] pixels, as Android turns a radius into one.
 *
 * @param sigma The standard deviation, in pixels.
 * @return The radius, or 0 where no radius gives so small a blur.
 */
internal fun blurRadius(sigma: Float): Float = ((sigma - SigmaBias) / SigmaPerRadius).coerceAtLeast(0f)

/** How far beyond the glass the page is recorded for a rim that mirrors it, past the furthest point the program reads there. */
internal val MirrorMargin = 18.dp

private const val SigmaPerRadius = 0.57735f
private const val SigmaBias = 0.5f
