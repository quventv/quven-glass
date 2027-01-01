package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round

/**
 * Specifies the look of an edit menu.
 *
 * @property style The material.
 * @property backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @property textStyle The typeface of the actions.
 * @property reduceMotion Whether motion is reduced.
 */
internal class EditMenuLook(val style: QuvenGlassStyle, val backdrop: QuvenGlassBackdrop?, val textStyle: TextStyle, val reduceMotion: Boolean)

/**
 * Draws the edit menu beside a selection: a capsule of the actions that fit, which a chevron expands into a menu of them all.
 *
 * @param request What asked for the menu; another one starts it again.
 * @param selection The selection's bounds, in the provider's coordinates.
 * @param origin The provider's place in the window.
 * @param actions The actions offered.
 * @param look What the menu is drawn with.
 * @param onDone Invoked once an action has run.
 */
@Composable
internal fun EditMenu(request: Any, selection: Rect, origin: Offset, actions: List<EditAction>, look: EditMenuLook, onDone: () -> Unit) {
    var expanded by remember(request) { mutableStateOf(false) }
    val appear = remember(request, expanded) { Animatable(0f) }
    LaunchedEffect(request, expanded) { appear.animateTo(1f, tween(AppearMillis)) }
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val metrics = if (standsInTabletWindow()) EditMenuMetrics.Tablet else EditMenuMetrics.Phone
    // What the bars and the keyboard leave of the window.
    val clear = WindowInsets.safeDrawing.let { bars -> bars.getTop(density).toFloat()..(window.height - bars.getBottom(density)).toFloat() }
    val place = EditMenuPlace(selection, origin, window, clear, metrics.sides, density)
    val room = minOf(window.width - place.margin * 2, with(density) { metrics.maxWidth.roundToPx() })
    val hairlines = remember { LaidOut(emptyList<Float>()) }
    val bar = remember(request) { LaidOut(Rect.Zero) }
    val run: (EditAction) -> Unit = { action ->
        action.run()
        onDone()
    }
    Layout(
        content = {
            Box(
                Modifier.graphicsLayer {
                    val shown = appear.value
                    alpha = shown
                    val grown = if (look.reduceMotion) 1f else AppearScale + (1f - AppearScale) * shown
                    scaleX = grown
                    scaleY = grown
                    // The expanded menu grows out of the chevron at the capsule's end.
                    transformOrigin = if (expanded) TransformOrigin(1f, 0f) else TransformOrigin.Center
                },
            ) {
                if (expanded) ExpandedEditMenu(actions, metrics.expanded, look, run) else EditMenuBar(actions, metrics, room, look, hairlines, { expanded = true }, run)
            }
        },
    ) { measurables, _ ->
        // The menu is as wide as its actions, up to its room.
        val tallest = if (expanded) (window.height - place.margin * 2).coerceAtLeast(0) else metrics.height.roundToPx()
        val menu = measurables.single().measure(Constraints(maxHeight = tallest))
        val size = Size(menu.width.toFloat(), menu.height.toFloat())
        val at = if (expanded) place.expandedFrom(bar.value, size) else place.beside(size).also { bar.value = Rect(it, size) }
        layout(0, 0) { menu.place(at.round()) }
    }
}

/**
 * Draws an edit menu's capsule: the actions that fit, parted by hairlines, and the chevron that expands the menu where some do not.
 *
 * @param actions The actions offered.
 * @param metrics The capsule's layout.
 * @param room The widest the capsule may stand, in pixels.
 * @param look What the capsule is drawn with.
 * @param hairlines Where its hairlines stand, from its layout to its drawing.
 * @param onExpand Expands the menu.
 * @param run Runs an action.
 */
@Composable
private fun EditMenuBar(
    actions: List<EditAction>,
    metrics: EditMenuMetrics,
    room: Int,
    look: EditMenuLook,
    hairlines: LaidOut<List<Float>>,
    onExpand: () -> Unit,
    run: (EditAction) -> Unit,
) {
    Layout(
        content = {
            actions.forEach { action -> EditMenuAction(action.label, metrics, look.textStyle) { run(action) } }
            EditMenuMore(metrics, onExpand)
        },
        modifier = Modifier
            .height(metrics.height)
            .liquidGlass(look.backdrop, look.style, CircleShape, reduceMotion = look.reduceMotion)
            .drawBehind {
                val tall = metrics.hairlineHeight.toPx()
                hairlines.value.forEach { x -> drawRect(metrics.hairlineColor, Offset(x, (size.height - tall) / 2f), Size(HairlineWidth.toPx(), tall)) }
            },
    ) { measurables, constraints ->
        val tall = constraints.maxHeight
        val hairline = HairlineWidth.roundToPx()
        val inset = metrics.endInset.roundToPx()
        val pieces = measurables.map { it.measure(Constraints(minHeight = tall, maxHeight = tall)) }
        val (items, more) = pieces.dropLast(1) to pieces.last()
        val fitting = editMenuFit(items.map { it.width }, room - inset * 2, more.width - inset, hairline)
        val shown = items.take(fitting)
        // No hairline parts the last action from the chevron.
        val starts = shown.indices.runningFold(inset) { x, index -> x + shown[index].width + if (index < shown.lastIndex) hairline else 0 }
        hairlines.value = (1..shown.lastIndex).map { (starts[it] - hairline).toFloat() }
        val expands = fitting < items.size
        layout(starts.last() + if (expands) more.width else inset, tall) {
            shown.forEachIndexed { index, piece -> piece.place(starts[index], 0) }
            if (expands) more.place(starts.last(), 0)
        }
    }
}

/**
 * Draws every action of an expanded edit menu on a menu's glass: the clipboard's actions side by side at its head, the
 * others one under another, each with its glyph where it has one.
 *
 * @param actions The actions, in the order they stand.
 * @param metrics The menu's layout.
 * @param look What the menu is drawn with.
 * @param run Runs an action chosen.
 */
@Composable
private fun ExpandedEditMenu(
    actions: List<EditAction>,
    metrics: QuvenGlassMenuMetrics,
    look: EditMenuLook,
    run: (EditAction) -> Unit,
) {
    val clipboard = actions.filter { it.kind.isClipboard }
    val others = actions - clipboard.toSet()
    val palette = clipboard.mapNotNull { action -> editGlyph(action)?.let { glyph -> PaletteAction(action.label, glyph) { run(action) } } }
    Box(Modifier.liquidGlass(look.backdrop, remember(look) { look.style.forMenus() }, RoundedCornerShape(metrics.cornerRadius), reduceMotion = look.reduceMotion)) {
        QuvenGlassMenu(metrics = metrics, textStyle = look.textStyle) {
            if (palette.isNotEmpty()) MenuPalette(palette)
            if (palette.isNotEmpty() && others.isNotEmpty()) QuvenGlassMenuDivider()
            others.forEach { action -> QuvenGlassMenuItem(action.label, onClick = { run(action) }, icon = editGlyph(action)) }
        }
    }
}

/**
 * Returns the glyph an expanded edit menu gives [action], one of its own for an action it knows.
 *
 * @param action The action.
 * @return The glyph, or `null` for an action the menu does not know.
 */
@Composable
private fun editGlyph(action: EditAction): Painter? = action.kind.glyph?.let { rememberVectorPainter(it) }

/**
 * Draws the chevron at the end of an edit menu, in a circle within the capsule's end, that expands the menu.
 *
 * @param metrics The capsule's layout.
 * @param onClick Invoked when the chevron is pressed.
 */
@Composable
private fun EditMenuMore(metrics: EditMenuMetrics, onClick: () -> Unit) {
    val inset = (metrics.height - MoreDiameter) / 2
    Box(
        Modifier
            .fillMaxHeight()
            .width(MoreDiameter + inset)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.CenterStart).size(MoreDiameter).background(MoreFill, CircleShape), contentAlignment = Alignment.Center) {
            GlassChevron(ChevronLook.More, Color.White)
        }
    }
}

/**
 * A value a layout writes and a later pass reads, unobserved, such as where the hairlines stand or where the capsule
 * last stood.
 *
 * @param T The type of the value.
 * @property value The value, as the last layout wrote it.
 */
private class LaidOut<T>(var value: T)

/**
 * Draws one action of an edit menu, lit while pressed.
 *
 * @param label The action's name.
 * @param metrics The capsule's layout.
 * @param textStyle The typeface of its name.
 * @param onClick Invoked when the action is chosen.
 */
@Composable
private fun EditMenuAction(label: String, metrics: EditMenuMetrics, textStyle: TextStyle, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    Box(
        Modifier
            .fillMaxHeight()
            .background(if (pressed) PressedColor else Color.Transparent)
            .clickable(interactionSource = presses, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = metrics.actionPadding),
        contentAlignment = Alignment.Center,
    ) {
        GlassWords(label, style = textStyle.merge(TextStyle(color = Color.White, fontSize = metrics.actionSize)), maxLines = 1)
    }
}

private val HairlineWidth: Dp = 1.dp
private val PressedColor = Color(0x1FFFFFFF)
private const val AppearMillis = 200
private const val AppearScale = 0.9f

// The chevron's circle at the end of the capsule.
private val MoreDiameter: Dp = 36.dp

private val MoreFill = Color(0x0FFFFFFF)
