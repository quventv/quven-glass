package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * Where an opened [QuvenGlassMorph] comes to rest, given the size its content asks for, the anchor it grows from and
 * the space it stands in, all in pixels.
 */
public fun interface QuvenGlassMorphPlacement {

    /**
     * Returns the top-start corner of the opened glass.
     *
     * @param size The opened glass's size.
     * @param anchor The bounds of the control the glass grows from.
     * @param space The size of the space the glass stands in.
     * @param density The density the placement is measured at.
     * @return The opened glass's top-start corner.
     */
    public fun place(size: IntSize, anchor: IntRect, space: IntSize, density: Density): IntOffset

    public companion object {
        /**
         * Returns the placement that hangs the opened glass from the anchor's top-right corner, as a menu opens from a
         * button in the window's top-right corner, kept at least [edge] inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun hangingFromTopRight(edge: Dp = 0.dp): QuvenGlassMorphPlacement = hangingFromTop(edge) { size, anchor -> anchor.right - size.width }

        /**
         * Returns the placement that hangs the opened glass from the anchor's top-left corner, as a menu opens from a
         * button in the window's top-left corner, kept at least [edge] inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun hangingFromTopLeft(edge: Dp = 0.dp): QuvenGlassMorphPlacement = hangingFromTop(edge) { _, anchor -> anchor.left }

        private fun hangingFromTop(edge: Dp, left: (IntSize, IntRect) -> Int): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                IntOffset(
                    left(size, anchor).keptInside(size.width, space.width, inset),
                    anchor.top.keptInside(size.height, space.height, inset),
                )
            }

        /**
         * Returns the placement that stands the opened glass over its anchor, as a system menu opens from its button:
         * aligned with the anchor's side nearer the space's edge, hanging from the anchor's top where the anchor stands in
         * the upper half of the space and the glass fits, and otherwise rising from the anchor's foot, kept at least [edge]
         * inside the space.
         *
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun overAnchor(edge: Dp = 0.dp): QuvenGlassMorphPlacement = QuvenGlassMorphPlacement { size, anchor, space, density ->
            val inset = with(density) { edge.roundToPx() }
            val left = alignedStart(size, anchor, space)
            val hangs = !opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat()) && anchor.top + size.height <= space.height - inset
            val rises = anchor.bottom - size.height >= inset
            val top = if (hangs || !rises) anchor.top else anchor.bottom - size.height
            IntOffset(left.keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
        }

        /**
         * Returns the placement that stands the opened glass above or below the anchor, [gap] away from it on the side
         * with more room, aligned with the anchor's side nearer the space's edge and kept at least [edge] inside the
         * space.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun aboveOrBelow(gap: Dp, edge: Dp): QuvenGlassMorphPlacement = beside(gap, edge, ::alignedStart)

        /**
         * Returns the placement that stands the opened glass below the anchor, [gap] away from it, wherever it fits there,
         * and above it otherwise, aligned with the anchor's side nearer the space's edge and kept at least [edge] inside
         * the space, as a context menu opens beside the card it lifts.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun belowWhereItFits(gap: Dp, edge: Dp): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                val apart = with(density) { gap.roundToPx() }
                val fitsBelow = anchor.bottom + apart + size.height + inset <= space.height
                val fitsAbove = anchor.top - apart - size.height - inset >= 0
                val below = fitsBelow || (!fitsAbove && !opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat()))
                val top = if (below) anchor.bottom + apart else anchor.top - apart - size.height
                IntOffset(alignedStart(size, anchor, space).keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
            }

        /**
         * Returns the placement that stands the opened glass above or below the anchor, [gap] away from it on the side
         * with more room, centred on it and kept at least [edge] inside the space.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun aboveOrBelowCentred(gap: Dp, edge: Dp): QuvenGlassMorphPlacement =
            beside(gap, edge) { size, anchor, _ -> (anchor.center.x - size.width / 2f).roundToInt() }

        private fun beside(gap: Dp, edge: Dp, left: (IntSize, IntRect, IntSize) -> Int): QuvenGlassMorphPlacement =
            QuvenGlassMorphPlacement { size, anchor, space, density ->
                val inset = with(density) { edge.roundToPx() }
                val apart = with(density) { gap.roundToPx() }
                val top = if (opensAbove(anchor.top.toFloat(), anchor.bottom.toFloat(), space.height.toFloat())) {
                    anchor.top - apart - size.height
                } else {
                    anchor.bottom + apart
                }
                IntOffset(left(size, anchor, space).keptInside(size.width, space.width, inset), top.keptInside(size.height, space.height, inset))
            }

        /**
         * Returns the placement that stands the opened glass above the anchor, centred on it, [gap] above it and at least
         * [edge] inside the space's sides, as a menu opens from an entry of a bar at the foot of the window.
         *
         * @param gap The room between the glass and the anchor.
         * @param edge The least room between the glass and the space's sides.
         * @return The placement.
         */
        public fun above(gap: Dp, edge: Dp): QuvenGlassMorphPlacement = QuvenGlassMorphPlacement { size, anchor, space, density ->
            val inset = with(density) { edge.roundToPx() }
            val x = (anchor.center.x - size.width / 2f).roundToInt().keptInside(size.width, space.width, inset)
            val y = (anchor.top - with(density) { gap.roundToPx() } - size.height).coerceAtLeast(0)
            IntOffset(x, y)
        }
    }
}

/**
 * The opening of a [QuvenGlassMorph]: whether the glass stands open, on its way or closed back into its control, and
 * where that control stands once [quvenGlassAnchor] marks it.
 */
@Stable
public class QuvenGlassMorphState {

    /** Gets how far a panel that arrives beside its control has come, from 0 to 1, past either end while its spring swings. */
    internal val progress: Animatable<Float, *> = Animatable(0f)

    /**
     * Gets a value indicating whether a panel beside the control has answered its press, which lets go of the control's light at once,
     * as a system popover does as it leaves its button.
     */
    internal val isAnswered: Boolean by derivedStateOf { progress.value > 0f }

    /** Gets the movement of a menu out of its control and back, which moves one body of glass. */
    internal val player: MorphPlayer = MorphPlayer()

    /** Gets the bounds of the control the glass grows from, in the window, or `null` while none is marked. */
    internal var anchorInWindow: Rect? by mutableStateOf(null)

    /** Gets a value indicating whether the open glass covers its control and rises above it. */
    internal var rises: Boolean by mutableStateOf(false)

    /** Gets where the open panel stands, in the morph's coordinates, or `null` before the morph has laid it out. */
    internal var openBounds: Rect? by mutableStateOf(null)

    /** Gets or sets the corner of the open panel nearest its control, which the panel keeps as it recedes. */
    internal var heldCorner: Offset by mutableStateOf(Offset.Zero)

    /** Gets the light a finger gathers on the open panel, where what the panel holds brings it. */
    internal val finger: FingerLight = FingerLight()

    /** Reads what this panel gives up while another is open from it. */
    internal var retreat: () -> MenuRetreat by mutableStateOf({ MenuRetreat.None })

    /** Gets the requester of the control's focus, which a menu opened from the keys hands back as it closes. */
    internal val anchorFocus: FocusRequester = FocusRequester()

    /**
     * Gets a value indicating whether the glass is on screen: opening, open or closing. The control it grows from hides
     * meanwhile, as the glass takes its place; the spring's swing past the closed state still counts as closing.
     */
    public val isShown: Boolean by derivedStateOf {
        progress.isRunning || progress.value != 0f || player.isShown
    }
}

/**
 * Marks the control a morph grows from, so a glass that opens elsewhere in the window, as a menu in a [QuvenGlassMenuHost] does,
 * grows out of it, and the focus a menu opened from the keys took returns to it.
 *
 * @param state The opening the control belongs to.
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassAnchor(state: QuvenGlassMorphState): Modifier =
    onGloballyPositioned { state.anchorInWindow = it.boundsInWindow() }.focusRequester(state.anchorFocus) then GlassAnchorElement(state)

/**
 * Marks the control a morph grows from.
 *
 * @param state The opening the control belongs to.
 * @param stretches Without effect: since iOS 27 the glass is the control as it lands, and nothing stretches.
 * @return The decorated modifier.
 */
@Deprecated("A control no longer stretches as its glass lands.", ReplaceWith("quvenGlassAnchor(state)"))
@Suppress("UNUSED_PARAMETER")
public fun Modifier.quvenGlassAnchor(state: QuvenGlassMorphState, stretches: Boolean): Modifier = quvenGlassAnchor(state)

/**
 * Creates and remembers a [QuvenGlassMorphState].
 *
 * @return The state.
 */
@Composable
public fun rememberQuvenGlassMorphState(): QuvenGlassMorphState = remember { QuvenGlassMorphState() }

/**
 * Opens a control into a panel as one piece of glass, as a system menu leaves its button since iOS 27: the control's own glass,
 * still lit by its press, travels and grows into the panel, the control's [face] fading at once and the panel's [content] coming
 * into focus on the way. It closes back into the control, which shows again once [QuvenGlassMorphState.isShown] is `false`. Where
 * motion is reduced, the glass and the panel fade in place.
 *
 * The morph fills its parent, in whose coordinates [anchor] and [placement] are measured, and handles no dismissal.
 * The panel stays composed while closed, outside the semantics tree.
 *
 * @param state The opening, which the control reads to hide while the glass is shown.
 * @param expanded Whether the panel is open.
 * @param anchor The bounds of the control the glass grows from, in the morph's coordinates.
 * @param width The open panel's width, or [Dp.Unspecified] for its content's own; its height is its content's.
 * @param placement Where the open panel stands.
 * @param modifier Modifier applied to the morph, which fills its parent.
 * @param style The material.
 * @param cornerRadius The radius of the open panel's corners; the closed glass takes the control's, half its shorter
 * side.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced.
 * @param face Draws the control's own face inside the glass while it starts to grow.
 * @param fromControl Whether the control's own glass becomes the panel, as a menu leaves its button; `false` grows the panel's
 * glass out of [anchor] and leaves what stands there, as a submenu grows out of its row.
 * @param content Draws the open panel.
 */
@Composable
public fun QuvenGlassMorph(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    anchor: Rect,
    width: Dp = Dp.Unspecified,
    placement: QuvenGlassMorphPlacement,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    cornerRadius: Dp = DefaultMorphCornerRadius,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    face: @Composable () -> Unit = {},
    fromControl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val glass = PanelGlass(style, cornerRadius, backdrop, reduceMotion)
    if (fromControl && !reduceMotion) {
        MorphingBody(state, expanded, anchor, placement, modifier, glass, width, face, content)
    } else {
        ArrivingPanel(state, expanded, SeedOrigin(anchor), anchor, placement, modifier, glass, width, content)
    }
}

/**
 * Opens a control into a panel as one piece of glass, optionally keeping a point towards it.
 *
 * @param keepsSource Whether the open panel keeps a point that reaches the far edge of [anchor].
 * @see QuvenGlassPopover
 */
@Deprecated("A panel that points at its control is a QuvenGlassPopover.")
@Composable
public fun QuvenGlassMorph(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    anchor: Rect,
    width: Dp = Dp.Unspecified,
    placement: QuvenGlassMorphPlacement,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    cornerRadius: Dp = DefaultMorphCornerRadius,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    face: @Composable () -> Unit = {},
    fromControl: Boolean = true,
    keepsSource: Boolean,
    content: @Composable () -> Unit,
) {
    if (keepsSource) {
        val origin = PointedOrigin(PointTarget(anchor, whenAbove = anchor.bottom, whenBelow = anchor.top), LocalDensity.current)
        ArrivingPanel(state, expanded, origin, anchor, placement, modifier, PanelGlass(style, cornerRadius, backdrop, reduceMotion), width, content)
    } else {
        QuvenGlassMorph(state, expanded, anchor, width, placement, modifier, style, cornerRadius, backdrop, reduceMotion, face, fromControl, content)
    }
}

/**
 * The origin of a panel that grows out of a shape drawn already, such as the row a submenu opens from.
 *
 * @param seed The shape's bounds.
 */
internal class SeedOrigin(private val seed: Rect) : GlassOrigin {
    override val motion: ArrivalMotion get() = SeedMotion

    override fun seed(open: Rect): Rect = seed

    private companion object {
        // Read on an iPhone with iOS 27, from the row of a menu to its submenu.
        val SeedMotion = ArrivalMotion(spring(dampingRatio = 1f, stiffness = 500f))
    }
}

/**
 * Draws a control's glass turning into the panel as one body, posed by the state's [MorphPlayer]: everything it moves is read as
 * it is laid out or drawn, so a frame composes nothing again.
 */
@Composable
private fun MorphingBody(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    anchor: Rect,
    placement: QuvenGlassMorphPlacement,
    modifier: Modifier,
    glass: PanelGlass,
    width: Dp,
    face: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val player = state.player
    LaunchedEffect(expanded) {
        state.progress.snapTo(0f)
        if (expanded) player.play(MorphScore.MenuOpening) else if (player.isShown) player.play(MorphScore.MenuClosing)
    }
    val frame = remember { MorphFrame() }
    val shown by remember(state) { derivedStateOf { state.isShown } }
    Layout(
        modifier = modifier,
        content = {
            MorphingGlass(state, frame, glass)
            Box(Modifier.clearAndSetSemantics {}.graphicsLayer { posedFace(player.pose) }) { if (expanded || shown) face() }
            Box(
                Modifier
                    .then(if (expanded) Modifier else Modifier.clearAndSetSemantics {})
                    .drawWithContent { frame.clipToBody(this) { drawContent() } }
                    .graphicsLayer { posedContent(player.pose, frame) },
            ) { content() }
        },
    ) { measurables, constraints ->
        val space = IntSize(constraints.maxWidth, constraints.maxHeight)
        val panel = measurables[2].measure(panelConstraints(width, space))
        if (!expanded && !shown) return@Layout layout(space.width, space.height) {}
        val open = state.open(IntSize(panel.width, panel.height), anchor, placement, space, this)
        val pose = player.pose
        val body = pose.bodyBetween(anchor, open, pose.swell.toPx())
        frame.update(body, lerp(glass.cornerRadius.toPx(), body.minDimension / 2f, pose.round), open, state.recession())
        val glassPlaceable = measurables[0].measure(Constraints.fixed(space.width, space.height))
        val facePlaceable = measurables[1].measure(Constraints.fixed(anchor.width.roundToInt(), anchor.height.roundToInt()))
        layout(space.width, space.height) {
            glassPlaceable.place(0, 0)
            facePlaceable.place((body.center.x - anchor.width / 2f).roundToInt(), (body.center.y - anchor.height / 2f).roundToInt())
            panel.place(open.topLeft.round())
        }
    }
}

/** Draws the body of glass at this frame, which recedes under a submenu. */
@Composable
private fun MorphingGlass(state: QuvenGlassMorphState, frame: MorphFrame, glass: PanelGlass) {
    val player = state.player
    val shape = remember(frame) { BodyShape(frame) }
    val still = remember { GlassLiftSource { 0f } }
    val lit = remember(player) { GlassLiftSource { player.pose.lit } }
    // Its button's glass lights as the button does; the panel's own material rules the rest.
    val style = glass.style
    val material = remember(style) { style.forButtons().touchedAs(style).copy(pressExpansion = 0.dp, rimGlow = style.rimGlow, backdropDim = style.backdropDim) }
    Box(
        Modifier
            .standingAt { frame.body }
            .graphicsLayer { alpha = player.pose.glass }
            .liquidGlass(glass.backdrop, material.receded(state.retreat()), shape, lift = still, adapts = false, glow = lit, finger = state.finger),
    )
}

// The control's own face, blurring away as its glass sets off.
private fun GraphicsLayerScope.posedFace(pose: MorphPose) {
    alpha = pose.face
    renderEffect = contentBlur((1f - pose.face) * FaceBlur.toPx())
}

// The panel's content, carried with the glass and coming into focus on the way.
private fun GraphicsLayerScope.posedContent(pose: MorphPose, frame: MorphFrame) {
    val moved = frame.body.center - frame.open.center
    alpha = pose.content
    scaleX = pose.zoom * frame.recession.scale
    scaleY = scaleX
    translationX = moved.x
    translationY = moved.y
    renderEffect = contentBlur((1f - pose.content) * ContentBlur.toPx())
}

/** How far the control's face is blurred as it goes. */
private val FaceBlur = 6.dp

/** The radius of an open morph's corners, unless the caller names another. */
public val DefaultMorphCornerRadius: Dp = 24.dp

/**
 * Returns whether glass placed beside an anchor stands above it: where there is more room above the anchor than below.
 *
 * @param top The anchor's top.
 * @param bottom The anchor's bottom.
 * @param height The height of the space the glass stands in.
 * @return `true` if the glass stands above the anchor; otherwise, `false`.
 */
internal fun opensAbove(top: Float, bottom: Float, height: Float): Boolean = top > height - bottom

// Aligns the glass with the anchor's side nearer the space's edge: its start on the left half, its end on the right.
private fun alignedStart(size: IntSize, anchor: IntRect, space: IntSize): Int =
    if (anchor.center.x > space.width / 2) anchor.right - size.width else anchor.left

// Moves a start along one axis so the extent it begins stands inside the space, or at the inset where it cannot.
internal fun Int.keptInside(extent: Int, space: Int, inset: Int): Int = keptBetween(inset, space - inset, extent)

// Moves a start along one axis so the extent it begins stands between two edges, or at the first where it cannot.
internal fun Int.keptBetween(first: Int, last: Int, extent: Int): Int = coerceIn(first, maxOf(first, last - extent))

// Moves a corner so the piece it begins stands in a room, or at the room's own corner where it cannot.
internal fun IntOffset.keptIn(room: IntRect, size: IntSize): IntOffset =
    IntOffset(x.keptBetween(room.left, room.right, size.width), y.keptBetween(room.top, room.bottom, size.height))

internal fun Rect.toIntRectRounded(): IntRect = IntRect(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())

/** How far the panel's words are blurred as the glass leaves its control. */
private val ContentBlur = 10.dp
