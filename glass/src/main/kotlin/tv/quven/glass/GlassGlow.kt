package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.toSize

/**
 * Takes the light of a page for the glass that stands on it: the glow of what lies about the glass, for large glass the haze of what lies farther,
 * and for a material that asks for it the light of the whole page.
 *
 * @param graphics The graphics context the layers are created in and released to.
 */
internal class GlassGlow(graphics: GraphicsContext) {

    private val near = BlurLadder(graphics)
    private val haze = BlurLadder(graphics)
    private val farther = BlurredPicture(graphics)

    /**
     * Records the light of [page].
     *
     * @param page The page.
     * @param about What of it has a part in the glow. What lies past it has none: the page stands mirrored there.
     * @param origin Where in the page the picture begins that the light is laid beside.
     * @param frost How the glass blurs.
     * @param far The light of the whole page, or `null` for a material that takes none.
     * @return The light, or `null` for glass that stands off the page.
     */
    fun DrawScope.recordLight(page: GraphicsLayer, about: Rect, origin: Offset, frost: QuvenGlassFrost, far: QuvenGlassFar?): GlassLight? {
        val blurs = Blur.None.stepsTo(frost.wide.toPx())
        val part = pageAbout(about, page.size.toSize(), blurs.last().share)
        if (part.isEmpty) return null
        val glow = near.run { climb(page, part, blurs) }
        val hazy = if (frost.haze > 0f) haze.run { climb(glow, glow.blur.stepsTo(frost.farther.toPx())) } else null
        return GlassLight(
            glow = PagePicture(glow, origin - part.topLeft),
            haze = hazy?.let { PagePicture(it, origin - part.topLeft) },
            far = far?.let { recordFar(page, it.sigma.toPx()) }?.let { PagePicture(it, origin) },
            share = frost.share,
            hazes = frost.haze,
        )
    }

    // So wide that a sixteenth of the page's size holds it all.
    private fun DrawScope.recordFar(page: GraphicsLayer, sigma: Float): BlurredPicture? {
        val part = page.whole.inWholePixelsAt(FarShare)
        return if (part.isEmpty) null else farther.apply { make(page, part, Blur(FarShare, sigma), TileMode.Clamp) }
    }

    /** Releases the layers. */
    fun release() {
        near.release()
        haze.release()
        farther.release()
    }

    private companion object {
        const val FarShare = 0.0625f
    }
}

/**
 * The light of a page recorded for a glass, to be laid beside the picture under it.
 *
 * @param glow The light of what lies about the glass.
 * @param haze The light of what lies farther about it, or `null` for glass that takes none.
 * @param far The light of the whole page, or `null` for a material that takes none.
 * @param share How much of the glow a press sees through the glass, from 0 to 1.
 * @param hazes How much of the haze the glass takes, from 0 to 1.
 */
internal class GlassLight(
    private val glow: PagePicture,
    private val haze: PagePicture?,
    private val far: PagePicture?,
    private val share: Float,
    private val hazes: Float,
) {

    /**
     * Returns where the light stands in a layer, one part beside the other.
     *
     * @param left Where the room for it begins there.
     * @param gap The room between two parts.
     * @return The aura.
     */
    fun shelvedFrom(left: Float, gap: Float): GlassAura {
        var free = left
        fun shelve(picture: PagePicture?): BlurShelf = picture?.shelfAt(free)?.also { free = it.bounds.right + gap } ?: BlurShelf.None
        return GlassAura(glow = shelve(glow), haze = shelve(haze), far = shelve(far), share, hazes)
    }

    /**
     * Draws the light into a layer.
     *
     * @param aura Where it stands there.
     */
    fun DrawScope.draw(aura: GlassAura) {
        glow.run { drawAt(aura.glow) }
        haze?.run { drawAt(aura.haze) }
        far?.run { drawAt(aura.far) }
    }
}

/**
 * A blur of a page to be laid beside a picture of it.
 *
 * @param picture The blur.
 * @param start Where in what it shows the picture begins, in the page's pixels.
 */
internal class PagePicture(private val picture: BlurredPicture, private val start: Offset) {

    /**
     * Returns where the blur stands in a layer.
     *
     * @param left Its left edge there.
     * @return The shelf.
     */
    fun shelfAt(left: Float): BlurShelf =
        Offset(left, 0f).let { BlurShelf(it + start * picture.blur.share, Rect(it, picture.layer.size.toSize()), picture.blur.share) }

    /**
     * Draws the blur into a layer.
     *
     * @param shelf Where it stands there.
     */
    fun DrawScope.drawAt(shelf: BlurShelf) = translate(shelf.bounds.left, shelf.bounds.top) { drawLayer(picture.layer) }
}

/**
 * What large glass takes of the light that lies farther about it than its glow, read on an iPhone and an iPad under panels from 100 to 260 pt over
 * pages of two colours, and under their menus.
 */
internal object GlassHaze {
    /** How much of the light by which the haze outshines the glow the glass gains. */
    const val Light: Float = 0.177f

    /** How much of its colour. */
    const val Colour: Float = 0.432f

    /** How much less of both for each part of the glow's luminance. */
    const val Sparing: Float = 2.56f
}
