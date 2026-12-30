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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/**
 * What a screen opens out of one of its controls in its [QuvenGlassMenuHost]: a menu, a context menu or a popover, each of which
 * draws itself on the stage the host gives it. The host rules what they share: one stands open at a time, a press elsewhere or Back
 * closes it, and the focus returns to its control.
 *
 * @property morph The opening, whose control the glass grows from.
 */
@Stable
internal abstract class GlassOpening(val morph: QuvenGlassMorphState) {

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
 * @property style The material.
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
    /** Gets the glass the openings are made of. */
    val glass: PanelGlass = PanelGlass(style, metrics.cornerRadius, backdrop, reduceMotion)
}

/**
 * Where a host draws what it opens.
 *
 * @property origin Where the host stands in the window.
 * @property size The host's size, in pixels.
 * @property roomTop The top edge of the room the system bars leave, in pixels.
 * @property roomBottom The bottom edge of that room, in pixels.
 * @property density The density the host is drawn at.
 * @property look The material and the layout.
 * @property panel The modifier of the open panel, which carries its focus.
 */
internal class OpeningStage(
    val origin: Offset,
    val size: IntSize,
    val roomTop: Float,
    val roomBottom: Float,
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
     * Returns the greatest height a panel takes in the room.
     *
     * @param taken What else stands in the room, in pixels.
     * @return The height.
     */
    fun panelHeight(taken: Float = 0f): Dp = with(density) { (roomBottom - roomTop - taken).coerceAtLeast(0f).toDp() } - MenuEdge * 2
}

/** A menu that takes the place of its control, whose glass it is made of. */
internal class MenuOpening(morph: QuvenGlassMorphState) : GlassOpening(morph) {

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
                // The side is the one the window gives the control, bars and all; the menu is only held clear of them.
                placement = placement.heldBetween(stage.roomTop, stage.roomBottom),
                modifier = Modifier.fillMaxSize(),
                style = look.style,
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
 * @param placement Where the open panel stands.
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
    placement: QuvenGlassMorphPlacement,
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
        onDispose { host.release(opening) }
    }
}

/**
 * Draws the entries of [opening] as a menu inside [glass], and over it the submenu one of its rows opens.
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
    val submenus = remember(opening) { SubmenuSlot() }
    SideEffect { opening.morph.coverage = submenus::coverage }
    // A submenu's glass stands over the page and the menu together.
    val stacked = remember(opening) { QuvenGlassBackdrop() }
    val submenu = submenus.shown
    Box(Modifier.fillMaxSize().then(if (submenu != null && ground != null) Modifier.quvenGlassSource(stacked, beneath = listOf(ground)) else Modifier)) {
        glass {
            CompositionLocalProvider(LocalSubmenuSlot provides submenus) {
                QuvenGlassMenu(
                    stage.panel.heightIn(max = maxHeight),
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
 * Draws [submenu] growing out of its entry's row over the menu [parent] holds open, as wide as that menu and headed by
 * the entry, its head centred on the row; Back or a press on the head closes it, and it closes with its menu.
 *
 * @param submenu The submenu.
 * @param slot The slot holding it.
 * @param parent The menu it opens over.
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
    val expanded = slot.expanded && parent.expanded
    LaunchedEffect(submenu) {
        snapshotFlow { slot.expanded || submenu.morph.isShown }.first { !it }
        slot.release(submenu)
    }
    if (expanded) BackHandler(onBack = slot::close)
    // The row as it stood when it was pressed, before its menu receded.
    val row = remember(submenu) { (submenu.morph.anchorInWindow ?: Rect.Zero).translate(-stage.origin) }
    val headCentre = look.metrics.verticalInset + look.metrics.rowHeight / 2
    QuvenGlassMorph(
        state = submenu.morph,
        expanded = expanded,
        anchor = row,
        placement = remember(headCentre, parent) { overRowOf(parent.morph, headCentre) },
        modifier = Modifier.fillMaxSize(),
        style = look.style,
        cornerRadius = look.metrics.cornerRadius,
        backdrop = ground,
        reduceMotion = look.reduceMotion,
        fromControl = false,
    ) {
        val width = with(LocalDensity.current) { row.width.toDp() }
        CompositionLocalProvider(LocalSubmenuSlot provides null) {
            QuvenGlassMenu(
                Modifier.width(width).heightIn(max = with(LocalDensity.current) { stage.size.height.toDp() } - MenuEdge * 2),
                metrics = look.metrics,
                colors = look.colors,
                textStyle = look.textStyle,
                onChosen = parent.onDismissRequest,
            ) {
                SubmenuHead(submenu, onClose = slot::close)
                QuvenGlassMenuDivider()
                EntriesColumn(rising = parent.morph.rises, submenu.content)
            }
        }
    }
}

/**
 * Returns the placement that stands a submenu over its entry's row in [menu], aligned with the row's start and its head on the row as the
 * menu recedes. Over a menu that rises from its control it rises too, as far as leaves its last entry a little above the menu's own.
 *
 * @param menu The menu the row is in.
 * @param headCentre The distance from the submenu's top to its head's middle.
 * @return The placement.
 */
private fun overRowOf(menu: QuvenGlassMorphState, headCentre: Dp): QuvenGlassMorphPlacement = QuvenGlassMorphPlacement { size, anchor, space, density ->
    with(density) {
        val onRow = menu.recession(coverage = 1f).of(anchor.center.toOffset()).y - (headCentre + HeadAboveRow).toPx()
        val lowest = menu.openBounds?.takeIf { menu.rises }?.let { it.bottom - FootAboveMenus.toPx() - size.height } ?: Float.POSITIVE_INFINITY
        IntOffset(anchor.left, minOf(onRow, lowest).roundToInt().coerceIn(0, (space.height - size.height).coerceAtLeast(0)))
    }
}

// Read on an iPhone with iOS 27: how far a submenu's head stands above its row's middle, and its foot above that of a menu that rises.
private val HeadAboveRow = 2.dp
private val FootAboveMenus = 12.dp
