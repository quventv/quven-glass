package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import kotlin.math.max

/**
 * Where a panel that opens beside its control, and does not take the control's place, arrives from.
 *
 * Read on an iPhone with iOS 27: a popover, a context menu and a submenu are one body of glass that grows from a seed to the open
 * panel, every measure of it on one spring, its words growing with it and all of it fading in along the same way.
 */
internal interface GlassOrigin {

    /** Gets the springs the panel arrives and leaves on. */
    val motion: ArrivalMotion

    /**
     * Returns the bounds the glass grows from.
     *
     * @param open The open panel's bounds.
     * @return The bounds, which may be empty.
     */
    fun seed(open: Rect): Rect

    /**
     * Returns the point the panel keeps towards what it came from.
     *
     * @param open The open panel's bounds.
     * @return The point, or `null` for a panel without one.
     */
    fun point(open: Rect): PanelPoint? = null
}

/**
 * The springs a panel arrives and leaves on.
 *
 * @property opening The spring it grows on.
 * @property closing The spring it leaves on.
 */
internal class ArrivalMotion(private val opening: SpringSpec<Float>, private val closing: SpringSpec<Float> = opening) {

    /**
     * Returns how the panel moves now.
     *
     * @param expanded Whether it opens.
     * @param reduceMotion Whether motion is reduced, which turns either spring into one short fade.
     * @return The animation.
     */
    fun spec(expanded: Boolean, reduceMotion: Boolean): AnimationSpec<Float> = when {
        reduceMotion -> tween(ReducedMotionFadeMillis)
        expanded -> opening
        else -> closing
    }
}

/**
 * The point of a panel, a wedge of glass joined to it.
 *
 * @property bounds The wedge's bounds, which reach inside the panel.
 * @property wedge 1 for a point that looks down, -1 for one that looks up, as [GlassForm.wedge] reads it.
 */
internal class PanelPoint(val bounds: Rect, val wedge: Float)

/**
 * The body of glass on its way from a seed to the open panel.
 *
 * @property seed What it grows from.
 * @property open The open panel's bounds.
 * @property cornerRadius The open panel's corner radius, in pixels.
 */
internal class GlassArrival(private val seed: Rect, private val open: Rect, private val cornerRadius: Float) {

    /**
     * Returns the body [progress] of the way.
     *
     * @param progress How far it has come, from 0 to 1, past either end while its spring swings.
     * @return The bounds.
     */
    fun body(progress: Float): Rect = lerp(seed, open, progress.coerceAtLeast(0f))

    /**
     * Returns the radius of the body's corners [progress] of the way: from a capsule's to the panel's own.
     *
     * @param progress How far it has come.
     * @return The radius, in pixels.
     */
    fun radius(progress: Float): Float = lerp(seed.minDimension / 2f, cornerRadius, progress.coerceIn(0f, 1f))
}

/**
 * Opens [content] as a panel of glass that arrives from [origin], and takes it back there.
 *
 * It fills its parent, in whose coordinates [anchor] and [placement] are measured, and handles no dismissal. The panel stays
 * composed while closed, outside the semantics tree. Where motion is reduced, it fades in place.
 *
 * @param state The opening.
 * @param expanded Whether the panel is open.
 * @param origin Where it arrives from.
 * @param anchor The bounds the panel is placed by.
 * @param placement Where the open panel stands.
 * @param modifier Modifier applied to the space it opens in.
 * @param width The open panel's width, or [Dp.Unspecified] for its content's own.
 * @param style The material.
 * @param cornerRadius The radius of the open panel's corners.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced.
 * @param content Draws the panel.
 */
@Composable
internal fun ArrivingPanel(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    origin: GlassOrigin,
    anchor: Rect,
    placement: QuvenGlassMorphPlacement,
    modifier: Modifier,
    width: Dp = Dp.Unspecified,
    style: QuvenGlassStyle,
    cornerRadius: Dp,
    backdrop: QuvenGlassBackdrop?,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val from by rememberUpdatedState(origin)
    LaunchedEffect(expanded, reduceMotion) {
        state.player.settle(MorphPose.Closed)
        state.progress.animateTo(if (expanded) 1f else 0f, from.motion.spec(expanded, reduceMotion))
    }
    val frame = remember { MorphFrame() }
    val shown = { state.progress.value.coerceIn(0f, 1f) }
    val leading = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 0f else 1f
    Layout(
        modifier = modifier,
        content = {
            ArrivingGlass(frame, { from.point(it) }, style, backdrop, Modifier.graphicsLayer { alpha = shown() })
            Box(
                Modifier
                    .then(if (expanded) Modifier else Modifier.clearAndSetSemantics {})
                    .drawWithContent { frame.clipToBody(this) { drawContent() } }
                    .graphicsLayer {
                        val body = frame.body
                        val open = frame.open
                        // The words fill the glass they stand on, from its leading corner.
                        val zoom = if (open.isEmpty) 1f else max(body.width / open.width, body.height / open.height)
                        transformOrigin = TransformOrigin(leading, 0f)
                        scaleX = zoom
                        scaleY = zoom
                        translationX = lerp(body.left - open.left, body.right - open.right, leading)
                        translationY = body.top - open.top
                        alpha = shown()
                        renderEffect = contentBlur((1f - alpha) * ArrivalBlur.toPx())
                    },
            ) { content() }
        },
    ) { measurables, constraints ->
        val space = IntSize(constraints.maxWidth, constraints.maxHeight)
        val panel = measurables[1].measure(panelConstraints(width, space))
        if (!expanded && !state.isShown) return@Layout layout(space.width, space.height) {}
        val open = state.open(IntSize(panel.width, panel.height), anchor, placement, space, this)
        val progress = if (reduceMotion) 1f else state.progress.value
        val arrival = GlassArrival(from.seed(open), open, cornerRadius.toPx())
        frame.update(arrival.body(progress), arrival.radius(progress), open)
        val glass = measurables[0].measure(Constraints.fixed(space.width, space.height))
        layout(space.width, space.height) {
            glass.place(0, 0)
            panel.place(open.topLeft.round())
        }
    }
}

/** Draws the body of glass at this frame, joined to the panel's point where it keeps one. */
@Composable
private fun ArrivingGlass(frame: MorphFrame, point: (Rect) -> PanelPoint?, style: QuvenGlassStyle, backdrop: QuvenGlassBackdrop?, modifier: Modifier) {
    val body = remember(frame) { BodyShape(frame) }
    val tip = remember(frame) { PointShape { point(frame.open) } }
    QuvenGlassContainer(modifier, style = style, spacing = PointJoin, backdrop = backdrop) {
        // The panel's glass never turns light.
        Box(Modifier.standingAt { frame.body }.liquidGlass(backdrop, style, body, adapts = false))
        // The static material draws each surface apart, so only joined glass keeps a point.
        if (backdrop != null && QuvenGlass.isLiquidSupported) {
            Box(
                Modifier
                    .standingAt { point(frame.open)?.bounds?.carriedWith(frame) ?: Rect.Zero }
                    .liquidGlass(backdrop, style, tip, adapts = false),
            )
        }
    }
}

// Where a part of the open panel stands while the panel's glass is on its way.
private fun Rect.carriedWith(frame: MorphFrame): Rect {
    val open = frame.open
    val body = frame.body
    if (open.isEmpty) return Rect.Zero
    val across = body.width / open.width
    val down = body.height / open.height
    return Rect(
        body.left + (left - open.left) * across,
        body.top + (top - open.top) * down,
        body.left + (right - open.left) * across,
        body.top + (bottom - open.top) * down,
    )
}

/** The wedge a panel's point is drawn as. */
private class PointShape(private val point: () -> PanelPoint?) : GlassFormShape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        RectangleShape.createOutline(size, layoutDirection, density)

    override fun form(size: Size, layoutDirection: LayoutDirection, density: Density): GlassForm {
        val radius = size.minDimension / 2f
        return GlassForm(Rect(Offset.Zero, size), radius, radius, radius, radius, point()?.wedge ?: 0f)
    }
}

/** A point joins its panel over a short reach, so it reads as a point and not as a swell. */
private val PointJoin = 8.dp

/** How far the words are blurred as they set out. */
private val ArrivalBlur = 3.dp
