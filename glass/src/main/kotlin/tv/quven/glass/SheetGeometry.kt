package tv.quven.glass

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Where a sheet stands in a window [height] tall, and how it looks there: the higher it stands between half height and full
 * height, the more opaque it turns and the darker the screen behind it.
 *
 * @property height The window's height, in pixels.
 * @property mediumTop The sheet's top at half height, in pixels from the window's top.
 * @property largeTop The sheet's top at full height, in pixels from the window's top.
 */
internal sealed class SheetGeometry(val height: Float, private val mediumTop: Float, private val largeTop: Float) {

    /** Gets the parts the sheet lays over its content. */
    open val furniture: SheetFurniture get() = SheetFurniture.Drawn

    /** Gets the sheet's outline. */
    open val shape: Shape = SheetShape

    /** Gets the colour of the opaque ground laid over the sheet's glass. */
    open val ground: Color = OpaqueSheet

    /**
     * Returns the top of a sheet resting at [detent].
     *
     * @param detent The detent.
     * @return The top, in pixels from the window's top.
     */
    fun topOf(detent: QuvenGlassSheetDetent): Float = when (detent) {
        QuvenGlassSheetDetent.Medium -> mediumTop
        QuvenGlassSheetDetent.Large -> largeTop
    }

    /**
     * Returns how far a sheet whose top stands at [top] has been drawn from half height to full height.
     *
     * @param top The sheet's top, in pixels.
     * @return The share, from 0 at half height or lower to 1 at full height.
     */
    open fun expansionAt(top: Float): Float = ((mediumTop - top) / (mediumTop - largeTop)).coerceIn(0f, 1f)

    /**
     * Returns the share of the opaque ground laid over the sheet's glass where its top stands at [top].
     *
     * @param top The sheet's top, in pixels.
     * @return The share, from 0 to 1.
     */
    fun opacityAt(top: Float): Float = smoothstep(OpaqueStart, OpaqueEnd, expansionAt(top))

    /**
     * Returns the share of black laid over the screen behind a sheet whose top stands at [top]: it dims as the sheet rises
     * to half height and darkens further on the way to full height.
     *
     * @param top The sheet's top, in pixels.
     * @return The share, from 0 to 1.
     */
    open fun dimAt(top: Float): Float = risenAt(top) * lerp(ScreenDim, LargeDim, expansionAt(top))

    /**
     * Returns the bounds of a sheet whose top stands at [top].
     *
     * @param top The sheet's top, in pixels.
     * @return The bounds, in pixels.
     */
    abstract fun boundsAt(top: Float): Rect

    /**
     * Returns how large what the sheet holds is drawn where its top stands at [top]: a sheet laid out for the width it has at full height keeps that
     * layout, drawn smaller, while it is narrower.
     *
     * @param top The sheet's top, in pixels.
     * @return The scale, 1 for its own size.
     */
    open fun scaleAt(top: Float): Float = 1f

    // How far the sheet has risen from below the window to half height, from 0 to 1.
    protected fun risenAt(top: Float): Float = ((height - top) / (height - mediumTop)).coerceIn(0f, 1f)

    companion object {
        /**
         * Returns how a sheet stands in a window [width] by [height]: as a card on a tablet, over the whole window on a phone
         * on its side, and rising from the bottom edge on a phone held upright.
         *
         * @param width The window's width, in pixels.
         * @param height The window's height, in pixels.
         * @param topInset The window's top inset, in pixels.
         * @param screenCorner The radius of the screen's corners, in pixels.
         * @param density The density the measurements are read at.
         * @return The geometry.
         */
        fun of(width: Float, height: Float, topInset: Float, screenCorner: Float, density: Density): SheetGeometry = with(density) {
            when {
                isTabletWindow(width, height) -> FloatingSheet(width, height, density)
                isLowWindow(width, height) -> CoveringSheet(width, height, screenCorner)
                else -> RisingSheet(width, height, topInset, screenCorner, density)
            }
        }
    }
}

/**
 * A phone's sheet, which rises from the bottom edge: at half height it floats a little inside the window, all it holds drawn as much smaller, and
 * draws nearer its edges on the way to full height. The corners at its foot run along the screen's.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @param topInset The window's top inset, where the sheet's top stands at full height, in pixels.
 * @param screenCorner The radius of the screen's corners, in pixels.
 * @param density The density the measurements are read at.
 */
internal class RisingSheet(private val width: Float, height: Float, topInset: Float, screenCorner: Float, density: Density) :
    SheetGeometry(height, mediumTop = height * (1f - MediumShare), largeTop = topInset) {

    private val inset = with(density) { SheetInset.toPx() }
    private val maxWidth = with(density) { SheetMaxWidth.toPx() }

    override val shape: Shape = with(density) { SheetCorner.toPx() }.let { head ->
        maxOf(head, screenCorner - inset).let { foot -> RoundedCornerShape(topStart = head, topEnd = head, bottomEnd = foot, bottomStart = foot) }
    }

    override fun boundsAt(top: Float): Rect {
        val gap = gapAt(top)
        val shown = widthWithin(gap)
        return Rect((width - shown) / 2f, top, (width + shown) / 2f, top + (height - top - gap).coerceAtLeast(0f))
    }

    override fun scaleAt(top: Float): Float = widthWithin(gapAt(top)) / widthWithin(0f)

    private fun gapAt(top: Float): Float = inset * (1f - expansionAt(top))

    private fun widthWithin(gap: Float): Float = minOf(width - 2f * gap, maxWidth).coerceAtLeast(1f)
}

/**
 * A tablet's sheet, a card in the middle of the window that keeps its width and slides down whole below half height.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @param foot How far from the window's top the card's foot stands, in pixels.
 * @param largeTop The card's top at full height, in pixels.
 * @param cardWidth The card's width, in pixels.
 */
internal class FloatingSheet private constructor(private val width: Float, height: Float, private val foot: Float, largeTop: Float, private val cardWidth: Float) :
    SheetGeometry(height, mediumTop = foot - (foot - largeTop) * FloatingMediumShare, largeTop) {

    private val mediumHeight = (foot - largeTop) * FloatingMediumShare

    /**
     * Initializes a new instance of the [FloatingSheet] class, where an iPad has its own in a window of that size.
     *
     * @param width The window's width, in pixels.
     * @param height The window's height, in pixels.
     * @param density The density the measurements are read at.
     */
    constructor(width: Float, height: Float, density: Density) :
        this(width, height, height - with(density) { FloatingBottomGap.toPx() }, with(density) { FloatingLargeTop.toPx() }, with(density) { FloatingWidth.toPx() })

    override fun boundsAt(top: Float): Rect {
        val shown = minOf(cardWidth, width)
        return Rect((width - shown) / 2f, top, (width + shown) / 2f, top + maxOf(foot - top, mediumHeight))
    }
}

/**
 * The sheet of a phone on its side, which has one height, the whole window's: opaque from edge to edge, in the corners of
 * the screen while it is drawn down.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @param screenCorner The radius of the screen's corners, in pixels.
 */
internal class CoveringSheet(private val width: Float, height: Float, screenCorner: Float) : SheetGeometry(height, mediumTop = 0f, largeTop = 0f) {

    override val furniture: SheetFurniture get() = SheetFurniture.Covering

    override val shape: Shape = RoundedCornerShape(screenCorner)

    override val ground: Color get() = Color.Black

    override fun expansionAt(top: Float): Float = 1f

    override fun dimAt(top: Float): Float = risenAt(top) * ScreenDim

    override fun boundsAt(top: Float): Rect = Rect(0f, top, width, top + height)
}

/**
 * The bar at the top of a sheet that rests at more than one height.
 *
 * @property top The room above it.
 * @property size Its size.
 */
internal class SheetGrabber(val top: Dp, val size: DpSize)

/**
 * The parts a sheet lays over its content, as the system does.
 *
 * @property grabber The grabber, or `null` for a sheet of one height.
 * @property contentInsets Reads the room about the content.
 */
internal class SheetFurniture private constructor(val grabber: SheetGrabber?, val contentInsets: @Composable () -> WindowInsets) {

    companion object {
        /** Gets the furniture of a sheet that is drawn up and down, the same on an iPhone with iOS 27 and on an iPad with iPadOS 27. */
        val Drawn: SheetFurniture = SheetFurniture(SheetGrabber(top = 6.dp, size = DpSize(60.dp, 4.dp))) { belowTop(24.dp) }

        /** Gets the furniture of a sheet that covers the window, measured on an iPhone on its side, whose content keeps clear of the camera. */
        val Covering: SheetFurniture = SheetFurniture(grabber = null) { WindowInsets.safeDrawing.union(WindowInsets(top = 24.dp)) }

        // The content under a sheet's own top and above the window's bottom bar.
        @Composable
        private fun belowTop(room: Dp): WindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom).add(WindowInsets(top = room))
    }
}

private const val OpaqueStart = 0.45f
private const val OpaqueEnd = 0.85f
private const val LargeDim = 0.85f
private val OpaqueSheet = Color(0xFF1B1A1D)

// Measured on the system's sheet on an iPhone with iOS 27.
private const val MediumShare = 0.523f
private val SheetInset = 8.dp
private val SheetCorner = 40.dp

// The outline of a sheet that floats, measured on an iPad.
private val SheetShape = RoundedCornerShape(39.dp)
private val SheetMaxWidth = 574.dp

// Measured on the system's sheet on an iPad, in a window 1180 by 820 and in one 820 by 1180.
private val FloatingWidth = 580.dp
private val FloatingBottomGap = 25.5.dp
private const val FloatingMediumShare = 0.56f
private val FloatingLargeTop = 32.dp
