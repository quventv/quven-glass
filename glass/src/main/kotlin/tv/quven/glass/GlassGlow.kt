package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.toSize

/**
 * Takes the light of a page for the glass that stands on it: the glow of what lies about the glass, with the haze of large glass over it, and
 * for a material that asks for it the light of the whole page.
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
        val hazed = if (frost.haze > 0f) recordHaze(glow, frost) else null
        return GlassLight(
            glow = PagePicture(glow, (origin - part.topLeft) * glow.blur.share, over = hazed),
            far = far?.let { recordFar(page, it.sigma.toPx()) }?.let { PagePicture(it, origin * it.blur.share) },
            share = frost.share,
        )
    }

    private fun DrawScope.recordHaze(glow: BlurredPicture, frost: QuvenGlassFrost): BlurredPicture =
        haze.run { climb(glow, glow.blur.stepsTo(frost.farther.toPx())) }.apply { layer.alpha = frost.haze }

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
 * @param far The light of the whole page, or `null` for a material that takes none.
 * @param share How much of the glow a press sees through the glass, from 0 to 1.
 */
internal class GlassLight(private val glow: PagePicture, private val far: PagePicture?, private val share: Float) {

    /**
     * Returns where the light stands in a layer, one part beside the other.
     *
     * @param left Where the room for it begins there.
     * @param gap The room between two parts.
     * @return The aura.
     */
    fun shelvedFrom(left: Float, gap: Float): GlassAura {
        val beside = glow.shelfAt(left)
        return GlassAura(beside, far?.shelfAt(beside.bounds.right + gap) ?: BlurShelf.None, share)
    }

    /**
     * Draws the light into a layer.
     *
     * @param aura Where it stands there.
     */
    fun DrawScope.draw(aura: GlassAura) {
        glow.run { drawAt(aura.glow) }
        far?.run { drawAt(aura.far) }
    }
}

/**
 * A blur of a page to be laid beside a picture of it.
 *
 * @param picture The blur.
 * @param start Where in it the picture begins, in the blur's pixels.
 * @param over A wider blur of the same part laid over it, or `null` for none.
 */
internal class PagePicture(private val picture: BlurredPicture, private val start: Offset, private val over: BlurredPicture? = null) {

    /**
     * Returns where the blur stands in a layer.
     *
     * @param left Its left edge there.
     * @return The shelf.
     */
    fun shelfAt(left: Float): BlurShelf =
        Offset(left, 0f).let { BlurShelf(it + start, Rect(it, picture.layer.size.toSize()), picture.blur.share) }

    /**
     * Draws the blur into a layer.
     *
     * @param shelf Where it stands there.
     */
    fun DrawScope.drawAt(shelf: BlurShelf) = translate(shelf.bounds.left, shelf.bounds.top) {
        drawLayer(picture.layer)
        over?.run { drawBack(onto = picture.scale) }
    }
}
