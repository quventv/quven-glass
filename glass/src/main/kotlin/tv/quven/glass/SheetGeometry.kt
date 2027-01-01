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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Where a sheet stands in a window of [width] by [height], and how it looks there: glass up to about halfway between half height and
 * full height, opaque beyond, over a screen dimmed alike at either. A sheet that rests at full height alone looks as it does there wherever
 * it stands.
 *
 * @property width The window's width, in pixels.
 * @property height The window's height, in pixels.
 * @property mediumTop The sheet's top at half height, in pixels from the window's top; [largeTop] for a sheet of full height alone.
 * @property largeTop The sheet's top at full height, in pixels from the window's top.
 */
internal sealed class SheetGeometry(protected val width: Float, val height: Float, private val mediumTop: Float, private val largeTop: Float) {

    /** Gets the parts the sheet lays over its content. */
    open val furniture: SheetFurniture get() = SheetFurniture.Drawn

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
     * @return The share, from 0 at half height or lower to 1 at full height; 1 anywhere for a sheet of full height alone.
     */
    fun expansionAt(top: Float): Float = if (mediumTop == largeTop) 1f else ((mediumTop - top) / (mediumTop - largeTop)).coerceIn(0f, 1f)

    /**
     * Returns whether a sheet whose top stands at [top] lies on its opaque ground, as it does from halfway between half height and full height.
     *
     * @param top The sheet's top, in pixels.
     * @return `true` where it is opaque; `false` where it is glass.
     */
    fun isOpaqueAt(top: Float): Boolean = expansionAt(top) > OpaqueFrom

    /**
     * Returns the share of black laid over the screen behind a sheet whose top stands at [top]: it dims as the sheet rises to the lowest height it
     * rests at, and no further beyond.
     *
     * @param top The sheet's top, in pixels.
     * @return The share, from 0 to 1.
     */
    fun dimAt(top: Float): Float = risenAt(top) * ScreenDim

    /**
     * Returns the outline of a sheet whose top stands at [top].
     *
     * @param top The sheet's top, in pixels.
     * @return The outline.
     */
    open fun shapeAt(top: Float): Shape = SheetShape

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

    // How far the sheet has risen from below the window to the lowest height it rests at, from 0 to 1.
    private fun risenAt(top: Float): Float = ((height - top) / (height - mediumTop)).coerceIn(0f, 1f)

    // The bounds of a sheet as wide as [shown], in the middle of the window.
    protected fun centred(shown: Float, top: Float, foot: Float): Rect = Rect((width - shown) / 2f, top, (width + shown) / 2f, foot)

    companion object {
        /**
         * Returns how a sheet stands in a window [width] by [height]: as a card on a tablet, over the whole window on a phone
         * on its side, and rising from the bottom edge on a phone held upright.
         *
         * @param width The window's width, in pixels.
         * @param height The window's height, in pixels.
         * @param topInset The window's top inset, in pixels.
         * @param screenCorner The radius of the screen's corners, in pixels.
         * @param detents The heights the sheet rests at.
         * @param density The density the measurements are read at.
         * @return The geometry.
         */
        fun of(
            width: Float,
            height: Float,
            topInset: Float,
            screenCorner: Float,
            detents: List<QuvenGlassSheetDetent>,
            density: Density,
        ): SheetGeometry = with(density) {
            val isTall = QuvenGlassSheetDetent.Medium !in detents
            when {
                isTabletWindow(width, height) -> if (isTall) FloatingSheet.centred(width, height, density) else FloatingSheet.low(width, height, density)
                isLowWindow(width, height) -> CoveringSheet(width, height, screenCorner)
                else -> RisingSheet(width, height, topInset, screenCorner, isTall, density)
            }
        }
    }
}

/**
 * A phone's sheet, which rises from the bottom edge: at half height it floats a little inside the window, all it holds drawn as much smaller, and
 * draws nearer its edges on the way to full height. The corners at its foot run along the screen's, and are square where it fills them.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @param topInset The window's top inset, where the sheet's top stands at full height, in pixels.
 * @param screenCorner The radius of the screen's corners, in pixels.
 * @param isTall Whether it rests at full height alone.
 * @param density The density the measurements are read at.
 */
internal class RisingSheet(width: Float, height: Float, topInset: Float, private val screenCorner: Float, isTall: Boolean, density: Density) :
    SheetGeometry(width, height, mediumTop = if (isTall) topInset else height * (1f - MediumShare), largeTop = topInset) {

    private val inset = with(density) { SheetInset.toPx() }
    private val maxWidth = with(density) { SheetMaxWidth.toPx() }
    private val head = with(density) { SheetCorner.toPx() }

    override fun shapeAt(top: Float): Shape {
        val foot = footAt(gapAt(top))
        return RoundedCornerShape(topStart = head, topEnd = head, bottomEnd = foot, bottomStart = foot)
    }

    override fun boundsAt(top: Float): Rect {
        val gap = gapAt(top)
        return centred(widthWithin(gap), top, maxOf(top, height - gap))
    }

    override fun scaleAt(top: Float): Float = widthWithin(gapAt(top)) / widthWithin(0f)

    private fun gapAt(top: Float): Float = inset * (1f - expansionAt(top))

    // As round as the screen's corners less the gap. On a screen less round than the sheet they start as the sheet's own, and come to the screen's.
    private fun footAt(gap: Float): Float = if (gap == 0f) 0f else maxOf(screenCorner - gap, head * gap / inset)

    private fun widthWithin(gap: Float): Float = minOf(width - 2f * gap, maxWidth).coerceAtLeast(1f)
}

/**
 * A tablet's sheet, a card that keeps its width, across the middle of the window, and slides down whole below the lowest height it rests at.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @param cardWidth The card's width, in pixels.
 * @param mediumTop The card's top at the lowest height it rests at, in pixels.
 * @param largeTop The card's top at full height, in pixels.
 * @param foot How far from the window's top the card's foot stands, in pixels.
 */
internal class FloatingSheet private constructor(
    width: Float,
    height: Float,
    private val cardWidth: Float,
    mediumTop: Float,
    largeTop: Float,
    private val foot: Float,
) : SheetGeometry(width, height, mediumTop, largeTop) {

    private val leastHeight = foot - mediumTop

    override val ground: Color get() = OpaqueCard

    override fun boundsAt(top: Float): Rect = centred(minOf(cardWidth, width), top, top + maxOf(foot - top, leastHeight))

    companion object {
        /**
         * Returns the card that rests at half height first: near the foot of the window, and drawn up from there.
         *
         * @param width The window's width, in pixels.
         * @param height The window's height, in pixels.
         * @param density The density the measurements are read at.
         * @return The sheet.
         */
        fun low(width: Float, height: Float, density: Density): FloatingSheet = with(density) {
            val foot = height - FloatingBottomGap.toPx()
            val largeTop = FloatingLargeTop.toPx()
            FloatingSheet(width, height, FloatingWidth.toPx(), mediumTop = foot - (foot - largeTop) * FloatingMediumShare, largeTop, foot)
        }

        /**
         * Returns the card that rests at full height alone: of one size, in the middle of the window.
         *
         * @param width The window's width, in pixels.
         * @param height The window's height, in pixels.
         * @param density The density the measurements are read at.
         * @return The sheet.
         */
        fun centred(width: Float, height: Float, density: Density): FloatingSheet = with(density) {
            val top = maxOf(FloatingLargeTop.toPx(), (height - CentredHeight.toPx()) / 2f)
            FloatingSheet(width, height, FloatingWidth.toPx(), mediumTop = top, largeTop = top, foot = height - top)
        }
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
internal class CoveringSheet(width: Float, height: Float, private val screenCorner: Float) : SheetGeometry(width, height, mediumTop = 0f, largeTop = 0f) {

    override val furniture: SheetFurniture get() = SheetFurniture.Covering

    override val ground: Color get() = Color.Black

    override fun shapeAt(top: Float): Shape = RoundedCornerShape(screenCorner)

    override fun boundsAt(top: Float): Rect = Rect(0f, top, width, top + height)
}

/**
 * The outline a sheet has where its top stands now.
 *
 * @param geometry Where the sheet stands in its window.
 * @param top Reads the sheet's top, in pixels from the window's top.
 */
internal class SheetOutline(private val geometry: SheetGeometry, private val top: () -> Float) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        geometry.shapeAt(top()).createOutline(size, layoutDirection, density)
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

// Measured on the system's sheet on an iPhone with iOS 27, held at seventeen heights.
private const val OpaqueFrom = 0.48f
private val OpaqueSheet = Color(0xFF1C1C1E)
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
private val CentredHeight = 660.dp

// Read over five pages on an iPad with iPadOS 27 and on a simulated one: no ground the system names has it.
private val OpaqueCard = Color(0xFF141912)
