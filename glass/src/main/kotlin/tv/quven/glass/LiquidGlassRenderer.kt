package tv.quven.glass

import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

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
 * [QuvenGlassStyle.backdropScale] where the material's frost asks for it, lays the glow of what lies about them beside it, and
 * draws them together at full size through the Liquid Glass program, over a soft shadow; the outline, the bent edge and the rim
 * keep the screen's full resolution.
 *
 * @param graphics The graphics context the layers are created in and released to.
 */
@RequiresApi(33)
internal class LiquidGlassRenderer(private val graphics: GraphicsContext) {

    private val softened: GraphicsLayer = graphics.createGraphicsLayer()
    private val glow: GraphicsLayer = graphics.createGraphicsLayer()
    private val haze: GraphicsLayer = graphics.createGraphicsLayer()
    private val farther: GraphicsLayer = graphics.createGraphicsLayer()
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
     */
    fun DrawScope.drawGlass(
        surfaces: List<GlassSurface>,
        style: QuvenGlassStyle,
        blend: Float,
        source: GraphicsLayer,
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
        if (blurs) softened.recordBlurred(this, source, Rect(origin, region.size.toSize()), share, sigma, if (style.blursWithin) TileMode.Mirror else TileMode.Clamp)
        val beside = record(region.size, if (frost.glows && !style.blursWithin) auraOf(source, forms, frost, style.far, sourceOffset, regionOrigin) else null) {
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
        graphics.releaseGraphicsLayer(glow)
        graphics.releaseGraphicsLayer(haze)
        graphics.releaseGraphicsLayer(farther)
    }

    // The glow of the page under the glass and a margin about it. What lies past the margin has no part in it: the page stands mirrored there.
    private fun DrawScope.auraOf(
        source: GraphicsLayer,
        forms: List<GlassForm>,
        frost: QuvenGlassFrost,
        far: QuvenGlassFar?,
        sourceOffset: Offset,
        regionOrigin: Offset,
    ): AuraPart? {
        val page = pageAbout(forms, frost.around.toPx(), sourceOffset, source.size.toSize()).inWholePixelsAt(AuraScale)
        if (page.isEmpty) return null
        glow.recordBlurred(this, source, page, AuraScale, frost.wide.toPx(), TileMode.Mirror)
        if (frost.haze > 0f) recordHaze(frost)
        val lit = far?.let { recordFar(source, it) }
        return AuraPart(
            glow = BlurPart((sourceOffset + regionOrigin - page.topLeft) * AuraScale, page.size * AuraScale, AuraScale),
            far = lit?.let { BlurPart((sourceOffset + regionOrigin) * FarScale, it, FarScale) },
            frost = frost,
        )
    }

    // The far wider part of large glass's glow, made of the glow itself, which holds nothing finer than its own pixels.
    private fun DrawScope.recordHaze(frost: QuvenGlassFrost) {
        val held = frost.wide.toPx() * AuraScale
        val wanted = HazeSigma.toPx() * AuraScale
        haze.recordBlurred(this, glow, Rect(Offset.Zero, glow.size.toSize()).inWholePixelsAt(AuraScale), AuraScale, sqrt(wanted * wanted - held * held), TileMode.Mirror)
        haze.alpha = frost.haze
    }

    // The light of the whole page, so wide that a sixteenth of its size holds it all. Returns its size there.
    private fun DrawScope.recordFar(source: GraphicsLayer, far: QuvenGlassFar): Size? {
        val page = Rect(Offset.Zero, source.size.toSize()).inWholePixelsAt(FarScale)
        if (page.isEmpty) return null
        farther.recordBlurred(this, source, page, FarScale, far.sigma.toPx(), TileMode.Clamp)
        return page.size * FarScale
    }

    // Records the picture under a region and, to its right with a gap between them, its blurs: the program reads one layer.
    private fun DrawScope.record(size: IntSize, aura: AuraPart?, picture: DrawScope.() -> Unit): GlassAura {
        val beside = aura?.glow?.shelfAt(size.width + ShelfGap) ?: BlurShelf.None
        val far = aura?.far?.shelfAt(beside.bounds.right + ShelfGap) ?: BlurShelf.None
        val right = maxOf(size.width.toFloat(), beside.bounds.right, far.bounds.right)
        val bottom = maxOf(size.height.toFloat(), beside.bounds.bottom, far.bounds.bottom)
        layer.record(IntSize(right.toInt(), bottom.toInt())) {
            clipRect(right = size.width.toFloat(), bottom = size.height.toFloat(), block = picture)
            if (aura == null) return@record
            translate(beside.bounds.left, beside.bounds.top) {
                drawLayer(glow)
                if (aura.frost.haze > 0f) scale(1f / AuraScale, 1f / AuraScale, pivot = Offset.Zero) { drawLayer(haze) }
            }
            if (aura.far != null) translate(far.bounds.left, far.bounds.top) { drawLayer(farther) }
        }
        return if (aura == null) GlassAura.None else GlassAura(beside, far, aura.frost.share)
    }

    /**
     * A blur recorded for a glass.
     *
     * @property start Where in it the picture recorded beside it begins, in its own pixels.
     * @property size Its size, in its own pixels.
     * @property scale Its size as a share of the page's.
     */
    private class BlurPart(val start: Offset, val size: Size, val scale: Float) {

        /**
         * Returns where the blur stands in a layer.
         *
         * @param left Its left edge there.
         * @return The shelf.
         */
        fun shelfAt(left: Float): BlurShelf = Offset(left, 0f).let { BlurShelf(it + start, Rect(it, size), scale) }
    }

    /**
     * The blurs recorded for a glass.
     *
     * @property glow The light of what lies about it.
     * @property far The light of the whole page, or `null` for a material that takes none.
     * @property frost How the glass blurs.
     */
    private class AuraPart(val glow: BlurPart, val far: BlurPart?, val frost: QuvenGlassFrost)

    // Records what [source] shows in [part], at [share] of its size, blurred by [sigma] pixels of the screen, and continued past its bounds
    // as [edge] says.
    private fun GraphicsLayer.recordBlurred(scope: DrawScope, source: GraphicsLayer, part: Rect, share: Float, sigma: Float, edge: TileMode) {
        with(scope) {
            record(IntSize(ceil(part.width * share).toInt(), ceil(part.height * share).toInt())) {
                scale(share, share, pivot = Offset.Zero) { translate(-part.left, -part.top) { drawLayer(source) } }
            }
        }
        val radius = blurRadius(sigma * share)
        renderEffect = if (radius < MinBlur) null else BlurEffect(radius, radius, edge)
        clip = true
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

        // The room between the picture and its blurs in the layer, in pixels.
        const val ShelfGap = 4f

        // The glow holds nothing finer than its own pixels at a quarter of the size.
        const val AuraScale = 0.25f
        const val FarScale = 0.0625f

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
