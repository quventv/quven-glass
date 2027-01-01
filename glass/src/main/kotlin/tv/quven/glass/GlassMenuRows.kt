package tv.quven.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

/**
 * Specifies the kind of a menu's row.
 *
 * @property closes Whether choosing it closes the menu.
 * @property bold Whether its name is drawn in bold.
 */
internal enum class RowKind(val closes: Boolean, val bold: Boolean) {
    /** An action of the menu. */
    Action(closes = true, bold = false),

    /** An entry that opens a second menu. */
    SubmenuEntry(closes = false, bold = false),

    /** The entry's name at the head of its menu, which goes back to the first one. */
    SubmenuHead(closes = false, bold = true),
}

/**
 * Draws a row of a [QuvenGlassMenu]: its glyph, its name and a trailing mark, lit while pressed.
 *
 * @param label The row's name.
 * @param onClick Invoked when the row is chosen.
 * @param modifier Modifier applied to the row.
 * @param icon The row's glyph, or `null` for none.
 * @param enabled Whether the row can be chosen.
 * @param ink The colour of the row's name and glyphs.
 * @param glyph The colour of its glyph.
 * @param kind What the row is.
 * @param held Whether the row stays lit, as the one a second menu stands beside does.
 * @param trailing Draws the mark at the row's end in the given colour, or `null` for none.
 */
@Composable
internal fun MenuItemRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: Painter?,
    enabled: Boolean,
    ink: Color,
    glyph: Color = ink,
    kind: RowKind = RowKind.Action,
    held: Boolean = false,
    trailing: (@Composable (Color) -> Unit)? = null,
) {
    val menu = LocalOpenMenu.current
    val metrics = menu.metrics
    if (icon != null) menu.counts(menu.contents::glyphs)
    MenuRowBody(onClick, enabled, Role.Button, modifier, kind.closes, held) {
        if (icon != null) MenuGlyph(icon, glyph, Modifier.padding(start = metrics.iconCentre + menu.choiceShift - metrics.iconSize / 2))
        val trailingRoom = if (trailing != null) metrics.iconSize + TrailingGap else 0.dp
        MenuLabel(label, ink, start = menu.labelStart, end = metrics.sideInset + trailingRoom, bold = kind.bold)
        if (trailing != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = metrics.trailingCentre - metrics.iconSize / 2).size(metrics.iconSize), contentAlignment = Alignment.Center) {
                trailing(ink)
            }
        }
    }
}

/**
 * Draws the chevron of a row that opens a second menu.
 *
 * @param color The chevron's colour.
 * @param turn Reads how far it has turned down, from 0 to 1.
 */
@Composable
internal fun MenuChevron(color: Color, turn: () -> Float) {
    Box(Modifier.size(ChevronBox), contentAlignment = Alignment.Center) { GlassChevron(ChevronLook.Menu, color, turn = turn) }
}

/**
 * Lays out a row of the open menu and answers its presses: the row registers where it stands for a sliding finger,
 * lights while held, after a press has lasted, or at once under a sliding finger, and counts its press into the menu's
 * wash.
 *
 * @param onClick Invoked when the row is chosen.
 * @param enabled Whether the row can be chosen.
 * @param role The row's role.
 * @param modifier Modifier applied to the row.
 * @param closes Whether choosing the row closes the menu.
 * @param held Whether the row stays lit.
 * @param content Draws the row's glyphs and name.
 */
@Composable
internal fun MenuRowBody(
    onClick: () -> Unit,
    enabled: Boolean,
    role: Role,
    modifier: Modifier,
    closes: Boolean = true,
    held: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val menu = LocalOpenMenu.current
    val touch = menu.touch
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val currentClick by rememberUpdatedState(onClick)
    val choose = remember(menu, closes) {
        {
            currentClick()
            if (closes) menu.onChosen()
        }
    }
    val row = remember(touch, choose) { MenuRow(choose) }
    row.enabled = enabled
    val lit = rowLight(focused, held)
    DisposableEffect(touch, row) {
        touch.rows += row
        onDispose { touch.rows -= row }
    }
    LaunchedEffect(pressed) { if (pressed) touch.holdRow(row) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = menu.metrics.rowHeight)
            .onPlaced { row.coordinates = it }
            .drawBehind { if (lit.value > 0f) drawRowLight(menu.metrics, menu.colors.highlight, lit.value, size.toRect()) }
            .clickable(interactionSource = interactionSource, indication = null, enabled = enabled, role = role, onClick = choose),
        contentAlignment = Alignment.CenterStart,
        content = content,
    )
}

/**
 * Returns how brightly a row lights by itself, whatever finger the menu follows: while a key or a remote stands on it, and less while a second menu
 * stands beside it, at once as the finger that opened it leaves.
 */
@Composable
private fun rowLight(focused: Boolean, held: Boolean): State<Float> = animateFloatAsState(
    if (focused) 1f else if (held) HeldLight else 0f,
    if (focused) tween(FocusMillis) else snap(),
    label = "highlight",
)

/**
 * Draws a row's glyph at the menu's glyph size, in the row's colour.
 *
 * @param painter The glyph.
 * @param ink The row's colour.
 * @param modifier Modifier applied to the glyph, which places it.
 */
@Composable
internal fun MenuGlyph(painter: Painter, ink: Color, modifier: Modifier) {
    Image(painter, contentDescription = null, modifier = modifier.size(LocalOpenMenu.current.metrics.iconSize), colorFilter = ColorFilter.tint(ink))
}

/**
 * Draws a row's name, wrapped onto a second line where the menu is at its widest, over its detail where it has one.
 *
 * @param text The name.
 * @param color The name's colour.
 * @param start The distance from the menu's start to the name.
 * @param end The least room after the name.
 * @param bold Whether the name is drawn in bold.
 * @param detail The smaller line under the name, or `null` for none.
 */
@Composable
internal fun MenuLabel(text: String, color: Color, start: Dp, end: Dp, bold: Boolean = false, detail: String? = null) {
    val menu = LocalOpenMenu.current
    // A second line adds its own height alone.
    val line = with(LocalDensity.current) { menu.metrics.labelSize.toDp() } * LabelLineHeight
    val breathing = ((menu.metrics.rowHeight - line) / 2).coerceAtLeast(LabelBreathing)
    Column(Modifier.padding(start = start, end = end, top = breathing, bottom = breathing)) {
        MenuText(text, color, menu.metrics.labelSize, menu, if (bold) FontWeight.SemiBold else null, maxLines = LabelLines)
        if (detail != null) MenuText(detail, menu.colors.title, menu.metrics.titleSize, menu)
    }
}

/**
 * Draws a menu's text in its typeface, one line unless a row's name asks for more.
 *
 * @param text The text.
 * @param color The text's colour.
 * @param size The text's size.
 * @param menu The menu the text stands in.
 * @param weight The text's weight, or `null` for the typeface's own.
 * @param maxLines The most lines the text takes.
 */
@Composable
internal fun MenuText(text: String, color: Color, size: TextUnit, menu: OpenMenu, weight: FontWeight? = null, maxLines: Int = 1) {
    GlassWords(
        text = text,
        style = menu.textStyle.merge(TextStyle(color = color, fontSize = size, fontWeight = weight, lineHeight = LabelSpacing.em)),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Draws the check of a chosen option.
 *
 * @param color The check's colour.
 * @param modifier Modifier applied to the check, which sizes it.
 */
@Composable
internal fun MenuCheck(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * CheckStart.x, size.height * CheckStart.y)
            lineTo(size.width * CheckTurn.x, size.height * CheckTurn.y)
            lineTo(size.width * CheckEnd.x, size.height * CheckEnd.y)
        }
        drawPath(path, color, style = Stroke(width = size.width * CheckStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private val TrailingGap = 8.dp
private const val FocusMillis = 180

// The light of the palette's held entry.
private const val HeldLight = 0.68f

private val CheckStart = Offset(0.06f, 0.53f)
private val CheckTurn = Offset(0.37f, 0.86f)
private val CheckEnd = Offset(0.94f, 0.12f)
private const val CheckStroke = 0.17f
private val ChevronBox = 13.dp
private const val LabelLines = 2

/** The height of a name's line, and the distance between two of them, as shares of its size. */
private const val LabelLineHeight = 1.22f

private const val LabelSpacing = 1.194f
private val LabelBreathing = 4.dp
