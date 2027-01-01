package tv.quven.glass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/**
 * The menus a screen opens: at most one stands open at a time, in the [QuvenGlassMenuHost] it is given to, while every
 * [QuvenGlassDropdown] under [LocalQuvenGlassMenuHost] asks to open its own.
 */
@Stable
public class QuvenGlassMenuHostState internal constructor() {

    /** Gets what stands open or closing, or `null` for none. */
    internal var shown: GlassOpening? by mutableStateOf(null)
        private set

    /**
     * Opens [opening], closing at once any other standing open.
     *
     * @param opening What to open.
     */
    internal fun open(opening: GlassOpening) {
        shown = opening
    }

    /**
     * Composes [opening] closed, so that it is drawn at once when it is asked for, unless another stands open.
     *
     * @param opening What to make ready.
     */
    internal fun ready(opening: GlassOpening) {
        if (shown == null) shown = opening
    }

    /**
     * Forgets [opening] if it is the one standing open.
     *
     * @param opening What to forget.
     */
    internal fun release(opening: GlassOpening) {
        if (shown === opening) shown = null
    }
}

/**
 * Creates and remembers a [QuvenGlassMenuHostState].
 *
 * @return The state.
 */
@Composable
public fun rememberQuvenGlassMenuHostState(): QuvenGlassMenuHostState = remember { QuvenGlassMenuHostState() }

/** Gets the menus the screen's [QuvenGlassDropdown]s open in, or `null` where no host is provided. */
public val LocalQuvenGlassMenuHost: ProvidableCompositionLocal<QuvenGlassMenuHostState?> = staticCompositionLocalOf { null }

/**
 * Draws the menu a screen has open above everything drawn before it, grown out of its control as one piece of glass,
 * over a layer that closes it on a press elsewhere and dims nothing; Back closes it too. A menu too tall for the host
 * stands 16 dp inside its edges and scrolls. Opened from the keys, the menu takes the focus to its first row and keeps
 * it among its rows until it closes, when the focus returns to its control. Place it last in the screen's root, where
 * it fills the window, and provide [state] through [LocalQuvenGlassMenuHost] to the content.
 *
 * @param state The menus the screen opens.
 * @param modifier Modifier applied to the host, which fills its parent.
 * @param style The glass the menus are made of, which the host turns into a menu's.
 * @param metrics The layout of the menus' rows.
 * @param colors The colours of the menus' rows.
 * @param textStyle The typeface of the menus' names and titles.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced.
 */
@Composable
public fun QuvenGlassMenuHost(
    state: QuvenGlassMenuHostState,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Phone,
    colors: QuvenGlassMenuColors = QuvenGlassMenuColors.Standard,
    textStyle: TextStyle = TextStyle.Default,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
) {
    val opening = state.shown ?: return
    var origin by remember { mutableStateOf<Offset?>(null) }
    val inputMode = LocalInputModeManager.current
    val focus = remember(opening) { FocusRequester() }
    var holdsFocus by remember(opening) { mutableStateOf(false) }
    val look = remember(style, metrics, colors, textStyle, backdrop, reduceMotion) { OpeningLook(style, metrics, colors, textStyle, backdrop, reduceMotion) }
    LaunchedEffect(opening) {
        snapshotFlow { opening.expanded || opening.morph.isShown || opening.morph.touch.isAwaited }.first { !it }
        state.release(opening)
    }
    // A panel opened from the keys takes the focus and returns it.
    LaunchedEffect(opening, opening.expanded) {
        if (opening.expanded && inputMode.inputMode == InputMode.Keyboard) {
            withFrameNanos {}
            focus.requestFocus()
        } else if (!opening.expanded && holdsFocus && opening.morph.anchorInWindow != null) {
            opening.morph.anchorFocus.requestFocus()
        }
    }
    // Closed, the host would keep the touches of the page beneath it.
    val watched = if (opening.expanded) Modifier.pointerInput(opening) { noteLifts(opening.morph.touch) } else Modifier
    BoxWithConstraints(modifier.fillMaxSize().onPlaced { origin = it.positionInWindow() }.then(watched)) {
        // The control's place is unknown until the host is placed.
        val placed = origin ?: return@BoxWithConstraints
        val density = LocalDensity.current
        if (opening.expanded) {
            BackHandler(onBack = opening.onDismissRequest)
            Box(
                Modifier
                    .fillMaxSize()
                    .then(opening.outsideModifier)
                    .pointerInput(opening) { keepPresses(opening.onDismissRequest) },
            )
        }
        opening.Draw(
            OpeningStage(
                origin = placed,
                size = IntSize(constraints.maxWidth, constraints.maxHeight),
                room = WindowInsets.safeDrawing.roomIn(IntSize(constraints.maxWidth, constraints.maxHeight), placed, density, LocalLayoutDirection.current),
                density = density,
                look = look,
                panel = opening.panelModifier
                    .focusRequester(focus)
                    .onFocusChanged { holdsFocus = it.hasFocus }
                    .focusProperties { onExit = { if (opening.expanded) cancelFocusChange() } }
                    .focusGroup(),
            ),
        )
    }
}

/**
 * Opens a glass menu out of the control [state] marks with [quvenGlassAnchor], in the [QuvenGlassMenuHost] the screen
 * provides through [LocalQuvenGlassMenuHost]. The dropdown draws nothing where it stands; the control hides while
 * [QuvenGlassMorphState.isShown] is `true`, as the glass takes its place.
 *
 * @param state The opening, whose control the menu grows from.
 * @param expanded Whether the menu is open.
 * @param onDismissRequest Invoked when the viewer closes the menu by a press elsewhere or Back, or chooses a row.
 * @param modifier Modifier applied to the open menu.
 * @param outsideModifier Modifier applied to the layer outside the menu that closes it.
 * @param placement Where the open menu stands.
 * @param face Draws the control's face inside the glass while it starts to grow.
 * @param content The menu's entries: [QuvenGlassMenuTitle], [QuvenGlassMenuItem], [QuvenGlassMenuChoice] and
 * [QuvenGlassMenuDivider].
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the dropdown.
 */
@Composable
public fun QuvenGlassDropdown(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    outsideModifier: Modifier = Modifier,
    placement: QuvenGlassMorphPlacement = DefaultDropdownPlacement,
    face: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val opening = remember(state) { MenuOpening(state) }
    SideEffect { opening.face = face }
    PresentOpening(opening, expanded, onDismissRequest, modifier, outsideModifier, placement, content)
}

/** The scope of a [QuvenGlassMenuBox]'s control: whether its menu is open, how to open it and what it grows from. */
@Stable
public interface QuvenGlassMenuBoxScope {

    /**
     * Gets the opening of the menu, which a control drawing glass of its own marks with [quvenGlassAnchor] and hides
     * by while [QuvenGlassMorphState.isShown] is `true`.
     */
    public val menuState: QuvenGlassMorphState

    /** Gets a value indicating whether the menu is open. */
    public val isMenuOpen: Boolean

    /**
     * Gets a value indicating whether the menu's glass is on screen, opening, open or closing; a glass control hides
     * meanwhile, as the menu takes its place.
     */
    public val isMenuShown: Boolean

    /** Opens the menu. */
    public fun openMenu()

    /**
     * Marks the control the menu grows out of.
     *
     * @return The decorated modifier.
     */
    public fun Modifier.menuAnchor(): Modifier
}

/**
 * Pairs a control with the glass menu it opens: the [control] opens the menu through its scope and marks itself with
 * [QuvenGlassMenuBoxScope.menuAnchor]; the menu closes on a choice, a press elsewhere or Back.
 *
 * @param menu The menu's entries.
 * @param placement Where the open menu stands.
 * @param face Draws the control's face inside the glass while it starts to grow.
 * @param control Draws the control.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the box.
 */
@Composable
public fun QuvenGlassMenuBox(
    menu: @Composable ColumnScope.() -> Unit,
    placement: QuvenGlassMorphPlacement = DefaultDropdownPlacement,
    face: @Composable () -> Unit = {},
    control: @Composable QuvenGlassMenuBoxScope.() -> Unit,
) {
    val scope = remember { MenuBoxScope() }
    scope.control()
    QuvenGlassDropdown(
        state = scope.menuState,
        expanded = scope.isMenuOpen,
        onDismissRequest = scope::closeMenu,
        placement = placement,
        face = face,
        content = menu,
    )
}

/** The [QuvenGlassMenuBoxScope] a [QuvenGlassMenuBox] gives its control. */
private class MenuBoxScope : QuvenGlassMenuBoxScope {
    override val menuState = QuvenGlassMorphState()
    override var isMenuOpen by mutableStateOf(false)
        private set
    override val isMenuShown: Boolean
        get() = menuState.isShown

    override fun openMenu() {
        isMenuOpen = true
    }

    /** Closes the menu. */
    fun closeMenu() {
        isMenuOpen = false
    }

    override fun Modifier.menuAnchor(): Modifier = quvenGlassAnchor(menuState)
}

/**
 * Returns this placement measured against [anchor] whatever anchor the morph grows from.
 *
 * @param anchor The bounds to place the glass beside.
 * @return The placement.
 */
internal fun QuvenGlassMorphPlacement.around(anchor: Rect): QuvenGlassMorphPlacement {
    val bounds = anchor.toIntRectRounded()
    return QuvenGlassMorphPlacement { size, _, space, density -> place(size, bounds, space, density) }
}

/**
 * Returns this placement measured inside the room between [top] and [bottom], so the glass stays clear of the system
 * bars the host spans.
 *
 * @param top The top edge of the room, in the host's pixels.
 * @param bottom The bottom edge of the room, in the host's pixels.
 * @return The placement.
 */
internal fun QuvenGlassMorphPlacement.within(top: Float, bottom: Float): QuvenGlassMorphPlacement {
    val shift = top.roundToInt()
    return QuvenGlassMorphPlacement { size, anchor, space, density ->
        val room = IntSize(space.width, (bottom.roundToInt() - shift).coerceIn(0, space.height))
        val placed = place(size, anchor.translate(0, -shift), room, density)
        IntOffset(placed.x, placed.y + shift)
    }
}

/**
 * Returns what these insets leave of a host that spans the window to its foot and its end.
 *
 * @param size The host's size, in pixels.
 * @param origin Where the host begins in the window.
 * @param density The density of the host.
 * @param direction The direction the host is laid out in.
 * @return The room, in the host's pixels.
 */
private fun WindowInsets.roomIn(size: IntSize, origin: Offset, density: Density, direction: LayoutDirection): Rect = Rect(
    left = (getLeft(density, direction) - origin.x).coerceAtLeast(0f),
    top = (getTop(density) - origin.y).coerceAtLeast(0f),
    right = (size.width - getRight(density, direction)).toFloat(),
    bottom = (size.height - getBottom(density)).toFloat(),
)

/**
 * Returns this placement, chosen for the whole window, moved no further than keeps the glass in [room].
 *
 * @param room The room, in the host's pixels.
 * @return The placement.
 */
internal fun QuvenGlassMorphPlacement.heldIn(room: Rect): QuvenGlassMorphPlacement {
    val bounds = room.toIntRectRounded()
    return QuvenGlassMorphPlacement { size, anchor, space, density -> place(size, anchor, space, density).keptIn(bounds, size) }
}

/**
 * Keeps a press anywhere on this layer, and whatever it goes on to do, from what lies under it, and invokes [onLift] as the
 * finger leaves, when the system closes its own.
 *
 * @param onLift Invoked when the last finger lifts, such as closing a menu.
 */
internal suspend fun PointerInputScope.keepPresses(onLift: () -> Unit = {}) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false).consume()
    do {
        val event = awaitPointerEvent()
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
    onLift()
}

// Sees every lift before the rows do, and consumes none.
private suspend fun PointerInputScope.noteLifts(touch: OpeningTouch) = awaitPointerEventScope {
    while (true) {
        awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.changedToUpIgnoreConsumed() }?.let { touch.release(it.uptimeMillis) }
    }
}

/** The least room between a menu and the host's edges, which also caps a long menu's height. */
internal val MenuEdge = 16.dp

internal val DefaultDropdownPlacement = QuvenGlassMorphPlacement.overAnchor(edge = MenuEdge)
