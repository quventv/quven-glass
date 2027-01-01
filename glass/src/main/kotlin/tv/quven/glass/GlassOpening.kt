package tv.quven.glass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.flow.first

/**
 * Represents what a screen opens out of a control in its [QuvenGlassMenuHost]: a menu, a context menu or a popover. The host
 * rules what they share: one stands open at a time, a press elsewhere or Back closes it, and the focus returns to its control.
 *
 * @property morph The opening, whose control the glass grows from.
 */
@Stable
internal abstract class GlassOpening(val morph: QuvenGlassMorphState) {

    /** Gets a value indicating whether it is composed while a finger rests on its control, before it is asked for. */
    abstract val isReadiedByTouch: Boolean

    /** Gets or sets a value indicating whether it is open. */
    var expanded: Boolean by mutableStateOf(false)

    /** Gets or sets what closes it. */
    var onDismissRequest: () -> Unit by mutableStateOf({})

    /** Gets or sets the modifier applied to the open panel. */
    var panelModifier: Modifier by mutableStateOf(Modifier)

    /** Gets or sets the modifier applied to the layer outside the panel. */
    var outsideModifier: Modifier by mutableStateOf(Modifier)

    /** Gets or sets where the open panel stands. */
    var placement: QuvenGlassMorphPlacement by mutableStateOf(DefaultDropdownPlacement)

    /** Gets or sets what the panel holds. */
    var content: @Composable ColumnScope.() -> Unit by mutableStateOf({})

    /**
     * Draws it, opening, open or closing.
     *
     * @param stage Where it is drawn.
     */
    @Composable
    abstract fun Draw(stage: OpeningStage)
}

/**
 * The material and the layout a host draws its openings with.
 *
 * @property style The material the screen gives, which each opening turns into its own.
 * @property metrics The layout of a menu's rows.
 * @property colors The colours of a menu's rows.
 * @property textStyle The typeface of the names.
 * @property backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @property reduceMotion Whether motion is reduced.
 */
internal class OpeningLook(
    val style: QuvenGlassStyle,
    val metrics: QuvenGlassMenuMetrics,
    val colors: QuvenGlassMenuColors,
    val textStyle: TextStyle,
    val backdrop: QuvenGlassBackdrop?,
    val reduceMotion: Boolean,
) {
    /** Gets the glass a menu is made of. */
    val menuGlass: PanelGlass = PanelGlass(style.forMenus(), metrics.cornerRadius, backdrop, reduceMotion)

    /** Gets the glass of a panel that is no menu. */
    val panelGlass: PanelGlass = PanelGlass(style.forPanels(), PanelCornerRadius, backdrop, reduceMotion)
}

/**
 * Represents the space a host gives an opening to draw in.
 *
 * @property origin Where the host stands in the window.
 * @property size The host's size, in pixels.
 * @property room What the system bars and the camera leave of the host, in pixels.
 * @property density The density the host is drawn at.
 * @property look The material and the layout.
 * @property panel The modifier of the open panel, which carries its focus.
 */
internal class OpeningStage(
    val origin: Offset,
    val size: IntSize,
    val room: Rect,
    private val density: Density,
    val look: OpeningLook,
    val panel: Modifier,
) {

    /**
     * Returns where the control of [morph] stands in the host.
     *
     * @param morph The opening the control belongs to.
     * @return The bounds, empty while no control is marked.
     */
    fun controlOf(morph: QuvenGlassMorphState): Rect = (morph.anchorInWindow ?: Rect.Zero).translate(-origin)

    /**
     * Returns the room of what keeps [inset] from the window's sides: a camera or a bar that takes more keeps it further off.
     *
     * @param inset The least distance from either side.
     * @return The room, in pixels.
     */
    fun roomOffTheSides(inset: Dp): Rect {
        val least = with(density) { inset.toPx() }
        return Rect(max(room.left, least), room.top, min(room.right, size.width - least), room.bottom)
    }

    /**
     * Returns the greatest height a panel takes in the room.
     *
     * @param taken What else stands in the room, in pixels.
     * @return The height.
     */
    fun panelHeight(taken: Float = 0f): Dp = with(density) { (room.height - taken).coerceAtLeast(0f).toDp() } - MenuEdge * 2
}

/** A menu that takes the place of its control, whose glass it is made of. */
internal class MenuOpening(morph: QuvenGlassMorphState) : GlassOpening(morph) {

    override val isReadiedByTouch: Boolean get() = true

    /** Gets or sets the control's face, drawn inside the glass while it starts to grow. */
    var face: @Composable () -> Unit by mutableStateOf({})

    @Composable
    override fun Draw(stage: OpeningStage) {
        val look = stage.look
        OpenedMenu(this, stage, stage.panelHeight(), look.backdrop) { entries ->
            QuvenGlassMorph(
                state = morph,
                expanded = expanded,
                anchor = stage.controlOf(morph),
                // The window chooses the side; the insets only bound the menu.
                placement = placement.heldIn(stage.roomOffTheSides(look.metrics.windowInset)),
                modifier = Modifier.fillMaxSize(),
                style = look.menuGlass.style,
                cornerRadius = look.metrics.cornerRadius,
                backdrop = look.backdrop,
                reduceMotion = look.reduceMotion,
                face = face,
                content = entries,
            )
        }
    }
}

/**
 * Asks the [QuvenGlassMenuHost] above to draw [opening], kept in step with the caller's parameters.
 *
 * @param opening What to open.
 * @param expanded Whether it is open.
 * @param onDismissRequest Invoked when the viewer closes it or chooses a row.
 * @param modifier Modifier applied to the open panel.
 * @param outsideModifier Modifier applied to the layer outside the panel that closes it.
 * @param placement Where the open panel stands, for an opening that finds no place of its own.
 * @param content What the panel holds.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above.
 */
@Composable
internal fun PresentOpening(
    opening: GlassOpening,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    outsideModifier: Modifier,
    placement: QuvenGlassMorphPlacement = DefaultDropdownPlacement,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = checkNotNull(LocalQuvenGlassMenuHost.current) { "A glass menu opens in a QuvenGlassMenuHost above it." }
    SideEffect {
        opening.expanded = expanded
        opening.onDismissRequest = onDismissRequest
        opening.panelModifier = modifier
        opening.outsideModifier = outsideModifier
        opening.placement = placement
        opening.content = content
    }
    LaunchedEffect(host, opening, expanded) {
        if (expanded) host.open(opening)
    }
    DisposableEffect(host, opening) {
        val touch = opening.morph.touch
        if (opening.isReadiedByTouch) touch.onAwaited = { host.ready(opening) }
        onDispose {
            touch.onAwaited = null
            host.release(opening)
        }
    }
}

/**
 * Draws the entries of [opening] as a menu inside [glass], and the submenu one of its rows opens.
 *
 * @param opening The menu.
 * @param stage Where it is drawn.
 * @param maxHeight The greatest height the menu takes before it scrolls.
 * @param ground What the menu's glass stands over, or `null` where it draws the static material.
 * @param glass Draws the glass the entries stand in.
 */
@Composable
internal fun OpenedMenu(
    opening: GlassOpening,
    stage: OpeningStage,
    maxHeight: Dp,
    ground: QuvenGlassBackdrop?,
    glass: @Composable (entries: @Composable () -> Unit) -> Unit,
) {
    val look = stage.look
    val submenus = remember(opening, look.metrics.submenuForm) { SubmenuSlot(look.metrics.submenuForm) }
    SideEffect { opening.morph.retreat = submenus::retreat }
    // A submenu's glass stands over the page and the menu together.
    val stacked = remember(opening) { QuvenGlassBackdrop() }
    val submenu = submenus.shown
    Box(Modifier.fillMaxSize().then(if (submenu != null && ground != null) Modifier.quvenGlassSource(stacked, beneath = listOf(ground)) else Modifier)) {
        glass {
            CompositionLocalProvider(LocalSubmenuSlot provides submenus) {
                QuvenGlassMenu(
                    stage.panel.heightIn(max = maxHeight).lightsUnderFinger(opening.morph.finger),
                    metrics = look.metrics,
                    colors = look.colors,
                    textStyle = look.textStyle,
                    onChosen = opening.onDismissRequest,
                    rising = opening.morph.rises,
                    content = opening.content,
                )
            }
        }
    }
    if (submenu != null) OpenSubmenu(submenu, submenus, opening, stage, stacked.takeIf { ground != null })
}

/**
 * Draws [submenu] growing out of its entry's row to where the menus' form stands it by the menu [parent] holds open; Back closes it, and it closes
 * with its menu.
 *
 * @param submenu The submenu.
 * @param slot The slot holding it.
 * @param parent The menu it opens from.
 * @param stage Where the menu is drawn.
 * @param ground What the submenu's glass stands over, or `null` where it draws the static material.
 */
@Composable
private fun OpenSubmenu(
    submenu: SubmenuRequest,
    slot: SubmenuSlot,
    parent: GlassOpening,
    stage: OpeningStage,
    ground: QuvenGlassBackdrop?,
) {
    val look = stage.look
    val form = look.metrics.submenuForm
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val isCarried = form.staysWithMenu && !look.reduceMotion
    val expanded = slot.expanded && (parent.expanded || isCarried)
    val isLeaving = isCarried && !parent.expanded
    val isLiquid = ground != null && QuvenGlass.isLiquidSupported
    // Its glass clears with the menu's.
    val clearing = remember(parent) { { whole: QuvenGlassStyle -> parent.morph.player.pose.clear(whole) } }
    LaunchedEffect(submenu, parent.expanded) {
        if (parent.expanded || !isCarried) return@LaunchedEffect
        snapshotFlow { parent.morph.isShown }.first { !it }
        slot.close()
        submenu.morph.progress.snapTo(0f)
    }
    LaunchedEffect(submenu) {
        snapshotFlow { slot.expanded || submenu.morph.isShown }.first { !it }
        slot.release(submenu)
    }
    SideEffect { submenu.morph.retreat = { form.ownRetreat } }
    if (slot.expanded && parent.expanded) BackHandler(onBack = slot::close)
    // The row's bounds when it was pressed.
    val row = remember(submenu) { (submenu.morph.anchorInWindow ?: Rect.Zero).translate(-stage.origin) }
    ArrivingPanel(
        state = submenu.morph,
        expanded = expanded,
        origin = remember(form, row, density) { form.origin(row, density) },
        anchor = row,
        placement = remember(form, look.metrics, stage.room.bottom, direction, parent) { form.placement(parent.morph, SubmenuRoom(look.metrics, stage.room.bottom, direction)) },
        modifier = if (isLeaving) {
            Modifier.fillMaxSize().clearAndSetSemantics {}.graphicsLayer {
                carriedBy(parent.morph, stage.controlOf(parent.morph), submenu.morph)
                alpha = parent.morph.player.pose.run { if (isLiquid) edge else opacity }
            }
        } else {
            Modifier.fillMaxSize()
        },
        glass = look.menuGlass.over(ground),
        shown = clearing.takeIf { isLeaving },
    ) {
        CompositionLocalProvider(LocalSubmenuSlot provides null) {
            QuvenGlassMenu(
                Modifier.width(form.widthFor(with(density) { row.width.toDp() })).heightIn(max = with(density) { stage.size.height.toDp() } - MenuEdge * 2)
                    .lightsUnderFinger(submenu.morph.finger)
                    .graphicsLayer { if (isLeaving && isLiquid) alpha = parent.morph.player.pose.opacity },
                metrics = look.metrics,
                colors = look.colors,
                textStyle = look.textStyle,
                onChosen = parent.onDismissRequest,
            ) {
                form.Head(submenu, onClose = slot::close)
                EntriesColumn(rising = parent.morph.rises, submenu.content)
            }
        }
    }
}

// Draws a submenu with the closing menu it was opened from.
private fun GraphicsLayerScope.carriedBy(menu: QuvenGlassMorphState, control: Rect, submenu: QuvenGlassMorphState) {
    val open = menu.openBounds ?: return
    val bounds = submenu.openBounds ?: return
    val pose = menu.player.pose
    val corner = Offset(
        if (control.center.x - bounds.left <= bounds.right - control.center.x) bounds.left else bounds.right,
        if (control.center.y - bounds.top <= bounds.bottom - control.center.y) bounds.top else bounds.bottom,
    )
    val kept = lerp(corner, control.center, CarriedPull)
    transformOrigin = TransformOrigin(kept.x / size.width, kept.y / size.height)
    scaleX = (pose.bodyBetween(control, open, swellPx = 0f).width / open.width).pow(CarriedHaste)
    scaleY = scaleX
}

// Where a carried submenu shrinks to, between its corner and the control.
private const val CarriedPull = 0.6f

// How far ahead of the menu's body it shrinks, as a power.
private const val CarriedHaste = 1.4f
