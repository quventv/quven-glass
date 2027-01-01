package tv.quven.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/**
 * Lays out the entries of a glass menu, the content a [QuvenGlassMorph] opens into: [QuvenGlassMenuTitle],
 * [QuvenGlassMenuItem], [QuvenGlassMenuChoice] and [QuvenGlassMenuDivider], one under another. The menu is as wide as
 * its longest row, between the widths [metrics] names, and scrolls where it is taller than the room it is given. A
 * finger that slides along a menu that does not scroll lights the row under it, with a tick each time it reaches
 * another, and chooses the row it lifts over, as on a system menu.
 *
 * @param modifier Modifier applied to the menu's column.
 * @param metrics The layout of the rows; the morph opening the menu takes its corner radius.
 * @param colors The colours of the rows.
 * @param textStyle The style the rows' names and the titles are drawn in; the menu sets their size and colour.
 * @param onChosen Invoked after any row is chosen, as a system menu closes on a choice.
 * @param rising Whether the menu rises from its control, which lists an untitled menu's entries from the foot up, the
 * first nearest the finger, as a system menu does.
 * @param content The menu's entries.
 */
@Composable
public fun QuvenGlassMenu(
    modifier: Modifier = Modifier,
    metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Phone,
    colors: QuvenGlassMenuColors = QuvenGlassMenuColors.Standard,
    textStyle: TextStyle = TextStyle.Default,
    onChosen: () -> Unit = {},
    rising: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val touch = remember(scroll) { MenuTouch(scroll) }
    val chosen by rememberUpdatedState(onChosen)
    val contents = remember { MenuContents() }
    val menu = remember(metrics, colors, textStyle, touch, contents) { OpenMenu(metrics, colors, textStyle, touch, contents) { chosen() } }
    val haptics = LocalHapticFeedback.current
    val wash by animateFloatAsState(
        if (touch.isTouched) 1f else 0f,
        tween(if (touch.isTouched) WashInMillis else WashOutMillis),
        label = "wash",
    )
    val submenus = LocalSubmenuSlot.current
    val capsule = remember(touch) { RowCapsule() }
    LaunchedEffect(capsule) { capsule.follow(touch) }
    CompositionLocalProvider(LocalOpenMenu provides menu) {
        Column(
            modifier
                .graphicsLayer { alpha = submenus?.retreat()?.opacity ?: 1f }
                .widthIn(min = metrics.width + menu.widening, max = metrics.maxWidth)
                .width(IntrinsicSize.Max)
                .onPlaced { touch.menu = it }
                .pointerInput(touch, haptics) { scrubRows(touch, haptics) }
                .drawBehind {
                    if (wash > 0f) drawRect(colors.pressWash, alpha = wash)
                    capsule.run { draw(metrics, colors.highlight) }
                }
                .verticalScroll(scroll)
                .padding(vertical = metrics.verticalInset),
            verticalArrangement = entriesArrangement(rising, contents),
            content = content,
        )
    }
}

/**
 * Draws a section's title in a [QuvenGlassMenu].
 *
 * @param text The title.
 * @param modifier Modifier applied to the title's row.
 */
@Composable
public fun QuvenGlassMenuTitle(text: String, modifier: Modifier = Modifier) {
    val menu = LocalOpenMenu.current
    val metrics = menu.metrics
    menu.counts(menu.contents::titles)
    Layout(
        content = { MenuText(text, menu.colors.title, metrics.titleSize, menu) },
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() }
            .padding(horizontal = metrics.sideInset),
    ) { measurables, constraints ->
        val title = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val height = (metrics.titleAbove + metrics.titleBelow).roundToPx()
        layout(maxOf(constraints.minWidth, title.width), height) {
            title.placeRelative(0, (metrics.titleAbove.toPx() - title.height / 2f).roundToInt())
        }
    }
}

/**
 * Draws one row of a [QuvenGlassMenu]: its glyph, its name and an optional trailing glyph, lit while pressed. In a menu
 * holding a choice the row moves past the column of checks.
 *
 * @param label The row's name.
 * @param onClick Invoked when the row is chosen.
 * @param modifier Modifier applied to the row.
 * @param icon The row's glyph, drawn in the row's colour, or `null` for none.
 * @param enabled Whether the row can be chosen; a disabled one is drawn dimmed and lights for no press.
 * @param destructive Whether the row's action cannot be undone, which draws it in the destructive colour.
 * @param color The colour of the row's name and glyphs, or [Color.Unspecified] for the menu's.
 * @param trailingIcon A glyph drawn at the row's end, or `null` for none.
 */
@Composable
public fun QuvenGlassMenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    color: Color = Color.Unspecified,
    trailingIcon: Painter? = null,
) {
    val menu = LocalOpenMenu.current
    val ink = menu.inkOf(enabled, color.takeOrElse { if (destructive) menu.colors.destructive else menu.colors.label })
    val glyph = if (enabled && !destructive && color.isUnspecified) menu.colors.glyph.takeOrElse { ink } else ink
    MenuItemRow(label, onClick, modifier, icon, enabled, ink, glyph, trailing = trailingIcon?.let { { tint -> MenuGlyph(it, tint, Modifier) } })
}

/**
 * Draws an entry of a [QuvenGlassMenu] that opens a second menu over this one, as a system menu's submenu does: its row
 * carries a chevron, and the second menu grows out of it, where [QuvenGlassMenuMetrics.submenuForm] stands it. On a phone that is over the
 * row, headed by the entry's own name, its chevron turned down, while this menu fades behind it, and a press on the head closes it; on a
 * tablet it is beside this menu, whose entry stays lit. A choice in the second menu closes both. Opens only in a menu a [QuvenGlassMenuHost]
 * draws.
 *
 * @param label The entry's name.
 * @param modifier Modifier applied to the row.
 * @param icon The entry's glyph, or `null` for none.
 * @param enabled Whether the entry can open its menu.
 * @param content The second menu's entries.
 * @throws IllegalStateException The menu does not stand in a [QuvenGlassMenuHost].
 */
@Composable
public fun QuvenGlassSubmenu(
    label: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val slot = checkNotNull(LocalSubmenuSlot.current) { "A submenu opens in a menu a QuvenGlassMenuHost draws." }
    val menu = LocalOpenMenu.current
    val morph = rememberQuvenGlassMorphState()
    val request = remember(morph) { SubmenuRequest(morph) }
    menu.counts(menu.contents::submenus)
    SideEffect {
        request.label = label
        request.icon = icon
        request.content = content
    }
    MenuItemRow(
        label = label,
        onClick = { slot.open(request) },
        modifier = modifier.quvenGlassAnchor(morph),
        icon = icon,
        enabled = enabled,
        ink = menu.inkOf(enabled, menu.colors.label),
        kind = RowKind.SubmenuEntry,
        held = slot.expanded && slot.shown === request && !menu.metrics.submenuForm.covers,
        trailing = { tint -> MenuChevron(tint, turn = { 0f }) },
    )
}

/**
 * Draws an option of a [QuvenGlassMenu], checked when chosen, as a picker or a toggle in a system menu draws it. A menu
 * holding one opens a column of checks before every row.
 *
 * @param label The option's name.
 * @param selected Whether the option is the one chosen, which its check marks.
 * @param onClick Invoked when the option is chosen.
 * @param modifier Modifier applied to the row.
 * @param enabled Whether the option can be chosen; a disabled one is drawn dimmed and lights for no press.
 * @param role The kind of option: [Role.RadioButton] for one of several, [Role.Checkbox] for a toggle.
 * @param detail A second, smaller line under the name, such as the direction of the order in force, or `null` for none.
 */
@Composable
public fun QuvenGlassMenuChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
    detail: String? = null,
) {
    val menu = LocalOpenMenu.current
    val metrics = menu.metrics
    val ink = menu.inkOf(enabled, menu.colors.label)
    menu.counts(menu.contents::choices)
    MenuRowBody(onClick, enabled, role, modifier.semantics { this.selected = selected }) {
        if (selected) {
            MenuCheck(
                color = ink,
                modifier = Modifier
                    .padding(start = metrics.checkCentre - metrics.checkSize / 2)
                    .size(metrics.checkSize),
            )
        }
        MenuLabel(label, ink, start = metrics.choiceLabelStart, end = metrics.sideInset, detail = detail)
    }
}

/**
 * Draws one [QuvenGlassMenuChoice] per option, the one in force checked, as a picker in a system menu draws them.
 *
 * @param T The type of an option.
 * @param options The options, in order.
 * @param selected The option in force.
 * @param label Names an option.
 * @param onSelect Invoked with the option chosen.
 */
@Composable
public fun <T> QuvenGlassMenuChoices(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    options.forEach { option ->
        QuvenGlassMenuChoice(label(option), selected = option == selected, onClick = { onSelect(option) })
    }
}

/**
 * Draws the line between two sections of a [QuvenGlassMenu].
 *
 * @param modifier Modifier applied to the divider's row.
 */
@Composable
public fun QuvenGlassMenuDivider(modifier: Modifier = Modifier): Unit = MenuDivider(LocalOpenMenu.current.metrics.dividerSpace, modifier)

@Composable
internal fun MenuDivider(below: Dp, modifier: Modifier = Modifier) {
    val menu = LocalOpenMenu.current
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = menu.metrics.sideInset)
            .padding(top = menu.metrics.dividerSpace, bottom = below)
            .height(menu.metrics.dividerHeight)
            .background(menu.colors.divider),
    )
}

internal const val PaletteGlyphTag = "quven-glass-palette-glyph"
private const val WashInMillis = 50
private const val WashOutMillis = 150
