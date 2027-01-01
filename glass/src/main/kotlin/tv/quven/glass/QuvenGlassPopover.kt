package tv.quven.glass

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Opens a popover out of the control [state] marks with [quvenGlassAnchor], in the [QuvenGlassMenuHost] the screen
 * provides through [LocalQuvenGlassMenuHost]: a panel of
 * [content] grows, whole, out of the edge of the control it points at, centred on it, and shrinks back there on close. It opens above the control,
 * or else below it, after it or before it, wherever it moves least to stay in the window.
 * The control stays where it stands; a press elsewhere or Back invokes [onDismissRequest].
 *
 * @param state The opening, whose control the popover points at.
 * @param expanded Whether the popover is open.
 * @param onDismissRequest Invoked when the viewer closes the popover.
 * @param modifier Modifier applied to the popover's panel, such as its padding.
 * @param content The popover's panel.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the popover.
 */
@Composable
public fun QuvenGlassPopover(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    PointingPanel(state, expanded, onDismissRequest, modifier, PointedOrigin.PopoverMotion, content)
}

/**
 * Opens a panel that points at the control [state] marks, as [QuvenGlassPopover] does, on a movement of its own.
 *
 * @param state The opening, whose control the panel points at.
 * @param expanded Whether the panel is open.
 * @param onDismissRequest Invoked when the viewer closes the panel.
 * @param modifier Modifier applied to the panel.
 * @param motion How it arrives and leaves.
 * @param content The panel.
 */
@Composable
internal fun PointingPanel(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    motion: ArrivalMotion,
    content: @Composable ColumnScope.() -> Unit,
) = PresentOpening(remember(state, motion) { PointingOpening(state, motion) }, expanded, onDismissRequest, modifier, outsideModifier = Modifier, content = content)

/** A panel of its own that points at the control it belongs to, which stays where it stands. */
private class PointingOpening(morph: QuvenGlassMorphState, private val motion: ArrivalMotion) : GlassOpening(morph) {

    override val isReadiedByTouch: Boolean get() = true

    @Composable
    override fun Draw(stage: OpeningStage) {
        val control = stage.controlOf(morph)
        ArrivingPanel(
            state = morph,
            expanded = expanded,
            origin = PointedOrigin(PointTarget(control), LocalDensity.current, motion),
            anchor = control,
            placement = PointingPlacement(stage.roomOffTheSides(if (standsInTabletWindow()) TabletSides else PhoneSides)),
            modifier = Modifier.fillMaxSize(),
            glass = stage.look.panelGlass,
        ) {
            Column(stage.panel.heightIn(max = stage.panelHeight()), content = content)
        }
    }
}

/**
 * Represents what a panel points at.
 *
 * @property control Its bounds, in pixels.
 * @property whenAbove Where the tip stands when the panel is above it.
 * @property whenBelow Where the tip stands when the panel is below it.
 */
internal class PointTarget(val control: Rect, val whenAbove: Float = control.top, val whenBelow: Float = control.bottom)

/**
 * Specifies the orientation of the edge that carries a panel's point.
 *
 * @property reluctance How much further another panel has to move before one of this kind stands in its place.
 */
internal enum class PointedEdge(val reluctance: Dp) {
    /** A horizontal edge, over or under the control. */
    Level(0.dp) {
        override fun along(way: IntOffset) = way.x

        override fun across(way: IntOffset) = way.y
    },

    /** A vertical edge, beside the control. */
    Upright(16.dp) {
        override fun along(way: IntOffset) = way.y

        override fun across(way: IntOffset) = way.x
    },
    ;

    /**
     * Returns the part of a way that follows the edge.
     *
     * @param way The way.
     * @return The part.
     */
    abstract fun along(way: IntOffset): Int

    /**
     * Returns the part of a way that leaves the edge or nears it.
     *
     * @param way The way.
     * @return The part.
     */
    abstract fun across(way: IntOffset): Int
}

/**
 * Specifies the direction a panel's point looks in, in the order the placements are tried.
 *
 * @property wedge How [GlassForm.wedge] writes it.
 * @property edge How the edge it stands on runs.
 */
internal enum class PointLooks(val wedge: Float, val edge: PointedEdge) {
    /** The point looks down, at a control under the panel. */
    Down(1f, PointedEdge.Level) {
        override fun tip(target: PointTarget) = Offset(target.control.center.x, target.whenAbove)

        override fun stand(size: IntSize, control: IntRect, gap: Int) = IntOffset(control.center.x - size.width / 2, control.top - gap - size.height)

        override fun bounds(tip: Offset, open: Rect, halfBase: Float, root: Float) = Rect(tip.x - halfBase, open.bottom - root, tip.x + halfBase, tip.y)
    },

    /** The point looks up, at a control over the panel. */
    Up(-1f, PointedEdge.Level) {
        override fun tip(target: PointTarget) = Offset(target.control.center.x, target.whenBelow)

        override fun stand(size: IntSize, control: IntRect, gap: Int) = IntOffset(control.center.x - size.width / 2, control.bottom + gap)

        override fun bounds(tip: Offset, open: Rect, halfBase: Float, root: Float) = Rect(tip.x - halfBase, tip.y, tip.x + halfBase, open.top + root)
    },

    /** The point looks left. */
    Left(-2f, PointedEdge.Upright) {
        override fun tip(target: PointTarget) = Offset(target.control.right, target.control.center.y)

        override fun stand(size: IntSize, control: IntRect, gap: Int) = IntOffset(control.right + gap, control.center.y - size.height / 2)

        override fun bounds(tip: Offset, open: Rect, halfBase: Float, root: Float) = Rect(tip.x, tip.y - halfBase, maxOf(open.left + root, tip.x), tip.y + halfBase)
    },

    /** The point looks right. */
    Right(2f, PointedEdge.Upright) {
        override fun tip(target: PointTarget) = Offset(target.control.left, target.control.center.y)

        override fun stand(size: IntSize, control: IntRect, gap: Int) = IntOffset(control.left - gap - size.width, control.center.y - size.height / 2)

        override fun bounds(tip: Offset, open: Rect, halfBase: Float, root: Float) = Rect(minOf(open.right - root, tip.x), tip.y - halfBase, tip.x, tip.y + halfBase)
    },
    ;

    /**
     * Returns where the tip of the point stands.
     *
     * @param target What it points at.
     * @return The tip.
     */
    abstract fun tip(target: PointTarget): Offset

    /**
     * Returns the bounds of the point.
     *
     * @param tip Where its tip stands.
     * @param open The panel's bounds.
     * @param halfBase Half its width where it meets the panel.
     * @param root How far it reaches inside the panel.
     * @return The bounds.
     */
    abstract fun bounds(tip: Offset, open: Rect, halfBase: Float, root: Float): Rect

    /**
     * Returns where a panel that points this way stands about its control, centred on it.
     *
     * @param size The panel's size.
     * @param control The bounds of the control.
     * @param gap The room between the two.
     * @return The panel's top left corner, wherever the window ends.
     */
    abstract fun stand(size: IntSize, control: IntRect, gap: Int): IntOffset

    companion object {
        /**
         * Returns which way a panel's point looks.
         *
         * @param target What it points at.
         * @param open The panel's bounds.
         * @return The way: to a side where the panel stands beside the target, and up or down elsewhere.
         */
        fun from(target: PointTarget, open: Rect): PointLooks {
            // A panel held in the window may overlap the control.
            val level = target.control.center.y in open.top..open.bottom
            return when {
                level && open.left >= target.control.center.x -> Left
                level && open.right <= target.control.center.x -> Right
                open.center.y < (target.whenAbove + target.whenBelow) / 2f -> Down
                else -> Up
            }
        }
    }
}

/**
 * The origin of a panel that points at something: the tip of its point, which the whole panel grows out of.
 *
 * @param target What it points at.
 * @param density The density the point is measured in.
 * @property motion How the panel arrives and leaves.
 */
internal class PointedOrigin(private val target: PointTarget, density: Density, override val motion: ArrivalMotion = PopoverMotion) : GlassOrigin {
    private val halfBase = with(density) { PointBase.toPx() } / 2f
    private val root = with(density) { PointRoot.toPx() }

    override fun seed(open: Rect): Rect = Rect(PointLooks.from(target, open).tip(target), Size.Zero)

    override fun point(open: Rect): PanelPoint {
        val looks = PointLooks.from(target, open)
        return PanelPoint(looks.bounds(looks.tip(target), open, halfBase, root), looks.wedge)
    }

    companion object {
        /** Gets the width of the point where it meets the panel. */
        val PointBase: Dp = 26.dp

        // How far the point reaches inside the panel.
        private val PointRoot = 9.dp

        /** Gets the movement of a popover. */
        val PopoverMotion: ArrivalMotion = ArrivalMotion(
            opening = spring<Float>(dampingRatio = 0.84f, stiffness = 400f).after(32),
            closing = spring<Float>(dampingRatio = 0.7f, stiffness = 290f).after(34),
        )

        /** Gets the movement of a confirmation, which sets off later. */
        val ConfirmationMotion: ArrivalMotion = ArrivalMotion(
            opening = spring<Float>(dampingRatio = 0.79f, stiffness = 310f).after(35),
            closing = spring<Float>(dampingRatio = 0.97f, stiffness = 390f).after(30),
        )
    }
}

// The least room between a popover and the window's sides.
private val PhoneSides = 27.dp
private val TabletSides = 11.5.dp

/** The room between a popover's panel and its control, which its point spans. */
internal val PopoverGap = 13.dp

// The corners of a popover and a confirmation.
internal val PanelCornerRadius = 34.dp

/**
 * Stands a popover above its control, below it, after it or before it, centred on it: whichever of the four moves it least to keep it in the window,
 * the first of them where two are alike. A place that puts its point on the round of a corner gives way to one that does not, or that does less.
 *
 * @param room The room it stands in, in pixels.
 */
internal class PointingPlacement(room: Rect) : QuvenGlassMorphPlacement {

    private val room = room.toIntRectRounded()

    override fun place(size: IntSize, anchor: IntRect, space: IntSize, density: Density): IntOffset = with(density) {
        PointLooks.entries.map { stand(it, size, anchor) }.minWith(compareBy(Stand::pastCorner, Stand::cost)).at
    }

    private fun Density.stand(looks: PointLooks, size: IntSize, anchor: IntRect): Stand {
        val centred = looks.stand(size, anchor, PopoverGap.roundToPx())
        val held = centred.keptIn(room, size)
        val edge = looks.edge
        val moved = held - centred
        val tip = edge.along(anchor.center - held)
        val straight = (PanelCornerRadius + PointedOrigin.PointBase / 2).toPx()
        return Stand(
            at = held,
            pastCorner = maxOf(0f, straight - tip, tip - (edge.along(IntOffset(size.width, size.height)) - straight)),
            cost = abs(edge.along(moved)) + abs(edge.across(moved)) * AcrossCost + edge.reluctance.toPx(),
        )
    }

    private class Stand(val at: IntOffset, val pastCorner: Float, val cost: Float)

    private companion object {
        // The cost of a move towards the control against one aside.
        const val AcrossCost = 0.5f
    }
}
