package tv.quven.glass

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp

/** Represents the placement of a panel's glass at the current frame, which the layout writes and the drawing observes. */
@Stable
internal class MorphFrame {

    /** Gets the glass at this frame. */
    var body: Rect by mutableStateOf(Rect.Zero)
        private set

    /** Gets the radius of the glass's corners at this frame, in pixels. */
    var radius: Float by mutableFloatStateOf(0f)
        private set

    /** Gets the control's own glass at this frame, empty while it is all in the body. */
    var disc: Rect by mutableStateOf(Rect.Zero)
        private set

    /** Gets where that glass flows together with the body at this frame, empty with it. */
    var joint: Rect by mutableStateOf(Rect.Zero)
        private set

    /** Gets the radius of the corners of the control's own glass at this frame, in pixels. */
    var discRadius: Float by mutableFloatStateOf(0f)
        private set

    /** Gets how far the middle of the control's own glass stands from that of its face. */
    var discFromFace: Offset by mutableStateOf(Offset.Zero)
        private set

    /** Gets where the panel stands open, which it is laid out at. */
    var open: Rect by mutableStateOf(Rect.Zero)
        private set

    /** Gets how the panel recedes under a submenu at this frame. */
    var recession: Recession by mutableStateOf(Recession.None)
        private set

    /** Gets how large the glass stands beside the open panel: the mean of the shares its width and its height have of the panel's. */
    val share: Float
        get() = if (open.isEmpty) 1f else (body.width / open.width + body.height / open.height) / 2f

    private val clip = Path()

    /**
     * Records the glass at this frame.
     *
     * @param body The glass.
     * @param radius The radius of its corners, in pixels.
     * @param open Where the panel stands open.
     * @param recession How the panel recedes under a submenu.
     * @param disc The control's own glass beside the body, empty for none.
     * @param discFromFace How far its middle stands from that of the control's face.
     * @param joint Where it flows together with the body.
     * @param discRadius The radius of its corners, in pixels.
     */
    fun update(body: Rect, radius: Float, open: Rect, recession: Recession, disc: Rect = Rect.Zero, discFromFace: Offset = Offset.Zero, joint: Rect = disc, discRadius: Float = disc.minDimension / 2f) {
        this.joint = joint
        this.discRadius = discRadius
        this.discFromFace = discFromFace
        this.disc = disc
        this.body = recession.of(body)
        this.radius = (radius * recession.scale).coerceIn(0f, this.body.minDimension.coerceAtLeast(0f) / 2f)
        this.open = open
        this.recession = recession
    }

    /**
     * Returns the glass as the panel's content sees it, which stands at its middle and is drawn larger.
     *
     * @param content The size the content is laid out at.
     * @param zoom How many times larger it is drawn.
     * @return The glass, in the content's own pixels.
     */
    fun bodyInContent(content: Size, zoom: Float): Rect {
        val size = body.size / zoom
        return Rect(content.center - Offset(size.width / 2f, size.height / 2f), size)
    }

    /**
     * Runs [block], clipped to the glass as it grows.
     *
     * @param scope The drawing scope of what is clipped.
     * @param origin Where that scope's origin stands.
     * @param block Draws what is clipped.
     */
    fun clipToBody(scope: ContentDrawScope, origin: Offset, block: () -> Unit) = clipTo(RoundRect(body.translate(-origin), CornerRadius(radius)), scope, block)

    /**
     * Runs [block], clipped to the control's own glass, or whole where the body holds it.
     *
     * @param scope The drawing scope of what is clipped.
     * @param block Draws what is clipped, about the middle of the scope, the face's.
     */
    fun clipToDisc(scope: ContentDrawScope, block: () -> Unit) {
        if (disc.isEmpty) return block()
        val seat = Rect(scope.center + discFromFace - Offset(disc.width / 2f, disc.height / 2f), disc.size)
        clipTo(RoundRect(seat, CornerRadius(discRadius)), scope, block)
    }

    private fun clipTo(outline: RoundRect, scope: ContentDrawScope, block: () -> Unit) {
        clip.rewind()
        clip.addOutline(Outline.Rounded(outline))
        with(scope) { clipPath(clip) { block() } }
    }
}

/**
 * The rounded shape glass takes at this frame.
 *
 * @param radius Reads the radius of its corners, in pixels.
 */
internal class FrameShape(private val radius: () -> Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(Offset.Zero, size), CornerRadius(radius().coerceAtMost(size.minDimension / 2f))))
}

/**
 * Returns the constraints a panel is measured with.
 *
 * @param width The panel's width, or [Dp.Unspecified] for its content's own.
 * @param space The space it opens in.
 * @return The constraints.
 */
internal fun Density.panelConstraints(width: Dp, space: IntSize): Constraints = if (width.isSpecified) {
    Constraints(minWidth = width.roundToPx(), maxWidth = width.roundToPx(), maxHeight = space.height)
} else {
    Constraints(maxWidth = space.width, maxHeight = space.height)
}

/**
 * Represents how far a menu stands back while a submenu is open over it.
 *
 * @property scale How large it stands, as a share of its own size.
 * @property about The point it keeps.
 */
internal class Recession(val scale: Float, private val about: Offset) {

    /**
     * Returns where [bounds] stand.
     *
     * @param bounds The bounds at full size.
     * @return The bounds, receded.
     */
    fun of(bounds: Rect): Rect = if (scale == 1f) bounds else Rect(of(bounds.topLeft), of(bounds.bottomRight))

    /**
     * Returns where [point] stands.
     *
     * @param point The point at full size.
     * @return The point, receded.
     */
    fun of(point: Offset): Offset = about + (point - about) * scale

    companion object {
        /** Gets a menu with nothing over it. */
        val None: Recession = Recession(1f, Offset.Zero)
    }
}

/**
 * Specifies what a menu gives up while another is open from it.
 *
 * @property scale How large it stands, as a share of its own size.
 * @property light What is left of the light from below on its rim.
 * @property opacity How much of its entries shows.
 */
@Immutable
internal data class MenuRetreat(val scale: Float, val light: Float = 1f, val opacity: Float = 1f) {

    /**
     * Returns this retreat on its way.
     *
     * @param share How far along it is, from 0 to 1.
     * @return The retreat so far.
     */
    fun at(share: Float): MenuRetreat = if (share == 0f) None else MenuRetreat(lerp(1f, scale, share), lerp(1f, light, share), lerp(1f, opacity, share))

    companion object {
        /** Gets the retreat of a menu that gives up nothing. */
        val None: MenuRetreat = MenuRetreat(scale = 1f)
    }
}

/**
 * Returns how the open panel recedes while another is open from it.
 *
 * @param retreat What it gives up.
 * @return The recession.
 */
internal fun QuvenGlassMorphState.recession(retreat: MenuRetreat = this.retreat()): Recession =
    if (retreat.scale == 1f || openBounds == null) Recession.None else Recession(retreat.scale, heldCorner)

/**
 * Returns the material of a menu as it recedes: the light from below fades on its rim.
 *
 * @param retreat What the menu gives up.
 * @return The material.
 */
internal fun QuvenGlassStyle.receded(retreat: MenuRetreat): QuvenGlassStyle =
    if (retreat.light == 1f) this else copy(rim = rim.copy(below = rim.below * retreat.light))

/**
 * Places a panel, telling whoever watches the opening where it stands open and whether it rises from its control: it does when it
 * ends at the control's foot, or above it where the space ends sooner, and not when it goes on past it or stands clear of the control.
 *
 * @param size The panel's size.
 * @param anchor The control's bounds.
 * @param placement Where the panel stands.
 * @param space The space it opens in.
 * @param density The density of the space.
 * @return The open panel's bounds.
 */
internal fun QuvenGlassMorphState.open(size: IntSize, anchor: Rect, placement: QuvenGlassMorphPlacement, space: IntSize, density: Density): Rect {
    val open = Rect(placement.place(size, anchor.toIntRectRounded(), space, density).toOffset(), size.toSize())
    rises = open.top < anchor.top && open.bottom in anchor.top..anchor.bottom + 1f
    openBounds = open
    val x = if (open.center.x >= anchor.center.x) open.left else open.right
    heldCorner = Offset(x, if (rises) open.bottom else open.top)
    return open
}

/**
 * Returns the blur of content as it comes into focus or leaves it, which needs Android 12.
 *
 * @param radius The radius, in pixels.
 * @return The blur, or `null` for none.
 */
internal fun contentBlur(radius: Float): RenderEffect? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > MinContentBlur) BlurEffect(radius, radius, TileMode.Decal) else null

private const val MinContentBlur = 0.5f
