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

/** Defines how the menu a [QuvenGlassSubmenu] opens stands to the one it opens from. */
@Immutable
public sealed class QuvenGlassSubmenuForm {

    /** Gets a value indicating whether the second menu covers the first; otherwise the entry it opens from stays lit. */
    internal abstract val covers: Boolean

    /** Gets a value indicating whether the first menu takes the second along as it closes; otherwise the second closes by itself. */
    internal abstract val staysWithMenu: Boolean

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
     * The submenu stands over the entry's row, as wide as the first menu and headed by the entry's own name. Over a menu that
     * rises from its control it rises too, as far as leaves its last entry a little above the menu's own.
     */
    public data object OverRow : QuvenGlassSubmenuForm() {
        internal override val covers: Boolean get() = true

        internal override val staysWithMenu: Boolean get() = true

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

        // How far the head stands above its row, and a rising foot.
        private val HeadAboveRow = 2.dp
        private val FootAboveMenus = 12.dp
    }

    /**
     * The submenu stands beside the first menu, its first entry level with the one it opens from: past the menu's end, or before
     * its start where the end leaves no room.
     */
    public data object Beside : QuvenGlassSubmenuForm() {
        internal override val covers: Boolean get() = false

        internal override val staysWithMenu: Boolean get() = false

        // The height of a row while two menus are open.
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

        // The overlap, the foot's gap and the initial scale.
        private val Overlap = 10.5.dp
        private val FootRoom = 29.dp
        private val SeedWidth = 105.dp
        private val SeedHeight = 22.dp
    }
}

/**
 * Represents the room a second menu stands in.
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
        // The springs of the second menu; it leaves faster than it comes.
        val BesideMotion = ArrivalMotion(
            opening = spring<Float>(dampingRatio = 0.83f, stiffness = 1160f).after(65),
            closing = tween(durationMillis = 67, easing = FastOutLinearInEasing),
        )
    }
}
