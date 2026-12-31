package tv.quven.glass

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import kotlin.math.roundToInt

/** How the menu a [QuvenGlassSubmenu] opens stands to the one it opens from. */
@Immutable
public sealed class QuvenGlassSubmenuForm {

    /** Gets a value indicating whether the second menu covers the first; otherwise the entry it opens from stays lit. */
    internal abstract val covers: Boolean

    /** Gets what the first menu gives up while the second is open. */
    internal abstract val retreat: MenuRetreat

    /** Gets what the second menu gives up itself. */
    internal abstract val ownRetreat: MenuRetreat

    /**
     * Returns where the second menu's glass arrives from.
     *
     * @param row The entry's row.
     * @param density The density the menus are drawn at.
     * @return The origin.
     */
    internal abstract fun origin(row: Rect, density: Density): GlassOrigin

    /**
     * Returns where the second menu stands.
     *
     * @param menu The menu it opens from.
     * @param room What the two have to stand in.
     * @return The placement, by the entry's row.
     */
    internal abstract fun placement(menu: QuvenGlassMorphState, room: SubmenuRoom): QuvenGlassMorphPlacement

    /**
     * Returns the second menu's width.
     *
     * @param row The width of the entry's row.
     * @return The width, or [Dp.Unspecified] for its entries' own.
     */
    internal abstract fun widthFor(row: Dp): Dp

    /**
     * Draws what heads the second menu's entries.
     *
     * @param submenu The second menu.
     * @param onClose Invoked when the viewer closes it from there.
     */
    @Composable
    internal abstract fun Head(submenu: SubmenuRequest, onClose: () -> Unit)

    /**
     * Over the entry's row and as wide as the first menu, headed by the entry's own name, as on an iPhone. Over a menu that rises from its control it
     * rises too, as far as leaves its last entry a little above the menu's own.
     */
    public data object OverRow : QuvenGlassSubmenuForm() {
        internal override val covers: Boolean get() = true

        // Read on an iPhone with iOS 27.
        internal override val retreat: MenuRetreat = MenuRetreat(scale = 0.9725f, light = 0.4f, opacity = 0.4f)

        internal override val ownRetreat: MenuRetreat get() = MenuRetreat.None

        internal override fun origin(row: Rect, density: Density): GlassOrigin = SeedOrigin(row)

        internal override fun placement(menu: QuvenGlassMorphState, room: SubmenuRoom): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, row, space, density ->
                with(density) {
                    val onRow = menu.recession(retreat).of(row.center.toOffset()).y - (room.metrics.firstRowCentre + HeadAboveRow).toPx()
                    val lowest = menu.openBounds?.takeIf { menu.rises }?.let { it.bottom - FootAboveMenus.toPx() - size.height } ?: Float.POSITIVE_INFINITY
                    IntOffset(row.left, minOf(onRow, lowest).roundToInt().coerceIn(0, (space.height - size.height).coerceAtLeast(0)))
                }
            }

        internal override fun widthFor(row: Dp): Dp = row

        @Composable
        internal override fun Head(submenu: SubmenuRequest, onClose: () -> Unit) {
            SubmenuHead(submenu, onClose)
            SubmenuHeadDivider()
        }

        // Read on an iPhone with iOS 27: how far the head stands above its row's middle, and the foot above that of a menu that rises.
        private val HeadAboveRow = 2.dp
        private val FootAboveMenus = 12.dp
    }

    /**
     * Beside the first menu, its first entry level with the one it opens from, as on an iPad: past the menu's end, or before its start where the
     * end leaves no room.
     */
    public data object Beside : QuvenGlassSubmenuForm() {
        internal override val covers: Boolean get() = false

        // Read on an iPad with iPadOS 27: the rows of both menus stand 37.6 pt apart where those of a menu alone stand 38.
        internal override val retreat: MenuRetreat = MenuRetreat(scale = 0.989f)

        internal override val ownRetreat: MenuRetreat get() = retreat

        internal override fun origin(row: Rect, density: Density): GlassOrigin = with(density) { BesideOrigin(row, SeedWidth.toPx(), SeedHeight.toPx()) }

        internal override fun placement(menu: QuvenGlassMorphState, room: SubmenuRoom): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, row, space, density ->
                with(density) {
                    val right = row.right - Overlap.toPx()
                    val left = row.left + Overlap.toPx() - size.width
                    val fitsRight = right + size.width <= space.width
                    val fitsLeft = left >= 0f
                    val goesRight = if (room.direction == LayoutDirection.Ltr) fitsRight || !fitsLeft else fitsRight && !fitsLeft
                    val level = menu.recession(retreat).of(row.center.toOffset()).y - room.metrics.firstRowCentre.toPx() * ownRetreat.scale
                    val lowest = room.bottom - FootRoom.toPx() - size.height * ownRetreat.scale
                    IntOffset(
                        (if (goesRight) right else left).roundToInt().coerceIn(0, (space.width - size.width).coerceAtLeast(0)),
                        minOf(level, lowest).roundToInt().coerceAtLeast(0),
                    )
                }
            }

        internal override fun widthFor(row: Dp): Dp = Dp.Unspecified

        @Composable
        internal override fun Head(submenu: SubmenuRequest, onClose: () -> Unit) = Unit

        // Read on an iPad with iPadOS 27: how far the second menu starts inside the first at its own size, what it leaves over the bar at the
        // window's foot, and what it grows from.
        private val Overlap = 10.5.dp
        private val FootRoom = 29.dp
        private val SeedWidth = 105.dp
        private val SeedHeight = 22.dp
    }
}

/**
 * What a second menu has to stand in.
 *
 * @property metrics The layout of both menus.
 * @property bottom The bottom edge of the room the system bars leave, in pixels.
 * @property direction The direction the menus are read in.
 */
internal class SubmenuRoom(val metrics: QuvenGlassMenuMetrics, val bottom: Float, val direction: LayoutDirection)

/**
 * The origin of a menu that opens beside the row it comes from: a sliver of glass at its edge nearest the row, level with the row's middle.
 *
 * @param row The row.
 * @param width The sliver's width, in pixels.
 * @param height The sliver's height, in pixels.
 */
internal class BesideOrigin(private val row: Rect, private val width: Float, private val height: Float) : GlassOrigin {
    override val motion: ArrivalMotion get() = BesideMotion

    override fun seed(open: Rect): Rect {
        val left = if (open.center.x > row.center.x) open.left else open.right - width
        return Rect(left, row.center.y - height / 2f, left + width, row.center.y + height / 2f)
    }

    private companion object {
        // Read on an iPad with iPadOS 27, from 13 frames of a menu of four entries, within a point; it leaves much faster than it came.
        val BesideMotion = ArrivalMotion(spring(dampingRatio = 0.83f, stiffness = 1160f), closing = tween(durationMillis = 67, easing = FastOutLinearInEasing))
    }
}
