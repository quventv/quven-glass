package tv.quven.glass

import android.os.Build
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
import kotlin.math.abs

/**
 * Where a panel's glass stands at this frame, written by the layout and read, observed, by the glass's placement and shape and by
 * the panel's clip, so all of them follow the glass as it grows.
 */
@Stable
internal class MorphFrame {

    /** Gets the glass at this frame. */
    var body: Rect by mutableStateOf(Rect.Zero)
        private set

    /** Gets the radius of the glass's corners at this frame, in pixels. */
    var radius: Float by mutableFloatStateOf(0f)
        private set

    /** Gets where the panel stands open, which it is laid out at. */
    var open: Rect by mutableStateOf(Rect.Zero)
        private set

    private val clip = Path()

    /**
     * Records the glass at this frame.
     *
     * @param body The glass.
     * @param radius The radius of its corners, in pixels.
     * @param open Where the panel stands open.
     */
    fun update(body: Rect, radius: Float, open: Rect) {
        this.body = body
        this.radius = radius.coerceIn(0f, body.minDimension.coerceAtLeast(0f) / 2f)
        this.open = open
    }

    /**
     * Runs [block], which draws the panel laid out where it stands open, clipped to the glass as it grows.
     *
     * @param scope The panel's drawing scope.
     * @param block Draws the panel.
     */
    fun clipToBody(scope: ContentDrawScope, block: () -> Unit) {
        clip.rewind()
        clip.addOutline(Outline.Rounded(RoundRect(body.translate(-open.topLeft), CornerRadius(radius))))
        with(scope) { clipPath(clip) { block() } }
    }
}

/** The rounded shape a panel's glass takes at this frame. */
internal class BodyShape(private val frame: MorphFrame) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(Offset.Zero, size), CornerRadius(frame.radius.coerceAtMost(size.minDimension / 2f))))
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
 * Places a panel, telling whoever watches the opening where it stands open and whether it rises from its control: it does when it
 * ends at the control's foot, and not when it is only held inside the space past it.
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
    rises = open.top < anchor.top && abs(open.bottom - anchor.bottom) < 1f
    openBounds = open
    return open
}

/**
 * Returns the blur of a panel's content as it comes into focus, which needs Android 12.
 *
 * @param radius The radius, in pixels.
 * @return The blur, or `null` for none.
 */
internal fun contentBlur(radius: Float): RenderEffect? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > MinContentBlur) BlurEffect(radius, radius, TileMode.Decal) else null

private const val MinContentBlur = 0.5f
