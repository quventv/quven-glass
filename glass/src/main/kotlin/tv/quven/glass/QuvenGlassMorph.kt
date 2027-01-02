package tv.quven.glass

import android.os.Build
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * The opening of a [QuvenGlassMorph]: whether the glass stands open, on its way or closed back into its control, and
 * where that control stands once [quvenGlassAnchor] marks it.
 */
@Stable
public class QuvenGlassMorphState {

    /** Gets how far a panel that arrives beside its control has come, from 0 to 1, past either end while its spring swings. */
    internal val progress: TimedValue = TimedValue(0f)

    /**
     * Gets a value indicating whether a panel beside the control has answered its press, which lets go of the control's light at once,
     * as a system popover does as it leaves its button.
     */
    internal val isAnswered: Boolean by derivedStateOf { progress.value > 0f }

    /** Gets a value indicating whether a panel beside the control shows or is about to, which lets go of the control's size. */
    internal val isUnderWay: Boolean by derivedStateOf { progress.isRunning || isAnswered }

    /** Gets the movement of a menu out of its control and back, which moves one body of glass. */
    internal val player: MorphPlayer = MorphPlayer()

    /** Gets the finger on the control, which a panel is made ready for and counts its movement from. */
    internal val touch: OpeningTouch = OpeningTouch()

    /** Gets the bounds of the control the glass grows from, in the window, or `null` while none is marked. */
    internal var anchorInWindow: Rect? by mutableStateOf(null)

    /** Gets a value indicating whether the open glass covers its control and rises above it. */
    internal var rises: Boolean by mutableStateOf(false)

    /** Gets where the open panel stands, in the morph's coordinates, or `null` before the morph has laid it out. */
    internal var openBounds: Rect? by mutableStateOf(null)

    /** Gets or sets where along its control the glass leaves it, as a share of its width, or `null` where the whole control turns into it. */
    internal var seat: Float? by mutableStateOf(null)

    /** Gets how the glass leaves its control and goes back into it. */
    internal val motion: MenuMotion get() = if (seat == null) MenuMotion.OfControl else MenuMotion.OfGroup

    /** Gets or sets the corner of the open panel nearest its control, which the panel keeps as it recedes. */
    internal var heldCorner: Offset by mutableStateOf(Offset.Zero)

    /** Gets the light of the press on the control, which its glass takes along as the panel opens out of it. */
    internal val press: FingerLight = FingerLight()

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
 * @param stretches Without effect.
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
 * Opens a control into a panel as one piece of glass: the control's own glass,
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
        ArrivingPanel(state, expanded, SeedOrigin(anchor), anchor, placement, modifier, glass, width, content = content)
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
        ArrivingPanel(state, expanded, origin, anchor, placement, modifier, PanelGlass(style, cornerRadius, backdrop, reduceMotion), width, content = content)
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
        val Settling = spring<Float>(dampingRatio = 1f, stiffness = 500f)
        val SeedMotion = ArrivalMotion(opening = Settling.after(33), closing = Settling)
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
        when {
            expanded -> player.play(state.motion.opening, state.touch)
            player.isShown -> {
                state.finger.extinguish()
                player.play(state.motion.closing, state.touch, delayMillis = if (state.retreat() == MenuRetreat.None) 0 else SubmenuHoldsMillis)
            }
        }
    }
    val frame = remember { MorphFrame() }
    val edge = glass.style.lens.takeIf { glass.backdrop != null && QuvenGlass.isLiquidSupported }
    val shown by remember(state) { derivedStateOf { state.isShown } }
    Layout(
        modifier = modifier,
        content = {
            MorphingGlass(state, frame, glass)
            Box(Modifier.clearAndSetSemantics {}.drawWithContent { frame.clipToDisc(this) { drawContent() } }.graphicsLayer { posedFace(player.pose) }) {
                if (expanded || shown) face()
            }
            Box(
                Modifier
                    .then(if (expanded) Modifier else Modifier.clearAndSetSemantics {})
                    .drawWithContent { frame.clipToBody(this, frame.open.topLeft) { drawContent() } }
                    .graphicsLayer { posedContent(player.pose, frame, edge) },
            ) { content() }
        },
    ) { measurables, constraints ->
        val space = IntSize(constraints.maxWidth, constraints.maxHeight)
        val panel = measurables[2].measure(panelConstraints(width, space))
        if (!expanded && !shown) return@Layout layout(space.width, space.height) {}
        val open = state.open(IntSize(panel.width, panel.height), anchor, placement, space, this)
        val pose = player.pose
        val seat = state.seatOn(anchor)
        val body = pose.bodyBetween(seat, open, pose.swell.toPx())
        val disc = pose.discBeside(anchor, body, open, this, seat)
        val isPart = state.seat != null
        // The face keeps its place on the whole control.
        val discFromFace = if (disc.isEmpty) Offset.Zero else pose.discRest(anchor, seat) - anchor.center
        frame.update(body, lerp(minOf(glass.cornerRadius.toPx(), body.minDimension * SmallestCorner), body.minDimension / 2f, pose.round), open, state.recession(), disc, discFromFace, pose.jointOf(disc, body, isPart), pose.discRadius(disc, isPart))
        val face = if (disc.isEmpty) body.center else disc.center - discFromFace
        val glassPlaceable = measurables[0].measure(Constraints.fixed(space.width, space.height))
        val facePlaceable = measurables[1].measure(Constraints.fixed(anchor.width.roundToInt(), anchor.height.roundToInt()))
        layout(space.width, space.height) {
            // The control shows by itself until the movement begins.
            if (shown) {
                glassPlaceable.place(0, 0)
                facePlaceable.place((face.x - anchor.width / 2f).roundToInt(), (face.y - anchor.height / 2f).roundToInt())
            }
            panel.place(open.topLeft.round())
        }
    }
}

/** Draws the body of glass at this frame, which recedes under a submenu, and the control's own glass on its corner or joined to it by a neck. */
@Composable
private fun MorphingGlass(state: QuvenGlassMorphState, frame: MorphFrame, glass: PanelGlass) {
    val player = state.player
    val shape = remember(frame) { FrameShape { frame.radius } }
    val own = remember(frame) { FrameShape { frame.discRadius } }
    val still = remember { GlassLiftSource { 0f } }
    val isLiquid = glass.backdrop != null && QuvenGlass.isLiquidSupported
    val receding = glass.style.receded(state.retreat())
    val cleared = remember(player) { { whole: QuvenGlassStyle -> player.pose.clear(whole) } }
    // Small, the panel's glass is still that of its open size.
    val side = remember(frame) { { frame.open.minDimension } }
    Box {
        GlassContainer(
            modifier = Modifier.matchParentSize().graphicsLayer { alpha = if (isLiquid) player.pose.edge else player.pose.opacity },
            style = receding,
            spacing = { player.pose.join },
            backdrop = glass.backdrop,
            shown = cleared,
        ) {
            Box(
                Modifier
                    .standingAt { frame.body }
                    .liquidGlass(glass.backdrop, receding, shape, lift = still, adapts = false, finger = state.finger, restSide = side),
            )
            // The static material draws surfaces apart, without a neck between them.
            if (isLiquid) {
                Box(
                    Modifier
                        .standingAt { frame.joint }
                        .liquidGlass(glass.backdrop, receding, own, lift = still, adapts = false, restSide = side),
                )
            }
        }
        ControlGlass(state, frame, glass, own)
    }
}

/** Draws the control's own glass, lit by its press: on the body's corner it no longer bends the page, and blurs as it goes. */
@Composable
private fun ControlGlass(state: QuvenGlassMorphState, frame: MorphFrame, glass: PanelGlass, own: Shape) {
    val player = state.player
    val material = remember(glass.style) { glass.style.forButtons().copy(pressExpansion = 0.dp) }
    val still = remember { GlassLiftSource { 0f } }
    val bent = remember(player) { { whole: QuvenGlassStyle -> if (state.carriesDisc) player.pose.clearDisc(whole) else whole } }
    Box(Modifier.drawWithContent { if (state.carriesDisc) frame.clipToBody(this, Offset.Zero) { drawContent() } else drawContent() }) {
        Box(
            Modifier
                .standingAt { frame.disc }
                .graphicsLayer {
                    val pose = player.pose
                    alpha = pose.discShows(isPart = state.seat != null)
                    if (state.carriesDisc) renderEffect = contentBlur((1f - pose.disc) * DiscBlur.toPx())
                }
                .liquidGlass(glass.backdrop, material, own, lift = still, adapts = false, finger = state.press, shown = bent),
        )
    }
}

// Whether the body takes the control's own glass along at this frame.
private val QuvenGlassMorphState.carriesDisc: Boolean
    get() = player.pose.carriesDisc(isPart = seat != null)

// The circle of a long control the glass leaves, or the control.
private fun QuvenGlassMorphState.seatOn(control: Rect): Rect =
    seat?.let { Rect(Offset(control.left + control.width * it, control.center.y), control.height / 2f) } ?: control

// The control's own face, blurring away as its glass sets off.
private fun GraphicsLayerScope.posedFace(pose: MorphPose) {
    alpha = pose.face
    renderEffect = contentBlur((1f - pose.face) * FaceBlur.toPx())
}

// The panel's content, which the glass's edge bends with the page.
private fun GraphicsLayerScope.posedContent(pose: MorphPose, frame: MorphFrame, edge: QuvenGlassLens?) {
    val moved = frame.body.center - frame.open.center
    alpha = pose.content
    scaleX = pose.zoom * frame.share
    scaleY = scaleX
    translationX = moved.x
    translationY = moved.y + pose.rideOf(frame.open.height.toDp()).toPx()
    val blur = contentBlur((1f - pose.content) * ContentBlur.toPx())
    renderEffect = if (edge == null || pose.warp <= 0.dp || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) blur
    else ContentLens.effect(frame.bodyInContent(size, scaleX), frame.radius / scaleX, edge.bevel.toPx() / scaleX, pose.warp.toPx() / scaleX, blur)
}

/** The radius of a small body's corners while it is least round, as a share of its size. */
private const val SmallestCorner = 0.24f

/** The time an open submenu holds its closing menu back. */
private const val SubmenuHoldsMillis = 22

/** The blur of the control's own glass as it goes from the body's corner. */
private val DiscBlur = 10.dp

/** The blur of the control's face as it goes. */
private val FaceBlur = 6.dp

/** The radius of an open morph's corners, unless the caller names another. */
public val DefaultMorphCornerRadius: Dp = 24.dp

internal fun Rect.toIntRectRounded(): IntRect = IntRect(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())

/** The blur of the panel's words as the glass leaves its control. */
private val ContentBlur = 10.dp
