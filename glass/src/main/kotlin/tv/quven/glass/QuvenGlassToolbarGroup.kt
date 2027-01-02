package tv.quven.glass

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Specifies the place of a toolbar, which sizes its buttons.
 *
 * @property side The side of a button, and the height of its group.
 */
public enum class QuvenGlassToolbarPlace(internal val side: Dp) {
    /** The toolbar stands over the top of a page, as a navigation bar. */
    Top(44.dp),

    /** The toolbar stands at the foot of a page, with larger buttons. */
    Foot(48.dp),
}

/**
 * Represents a member of a [QuvenGlassToolbarGroup]: a [QuvenGlassToolbarItem] acts, a [QuvenGlassToolbarMenu] opens.
 *
 * @property icon The member's glyph.
 * @property contentDescription The member's name.
 */
@Immutable
public sealed class QuvenGlassToolbarEntry(
    public val icon: Painter,
    public val contentDescription: String,
) {
    /** The entries of the menu the member opens, or `null` for one that opens none. */
    internal abstract val menu: (@Composable ColumnScope.() -> Unit)?

    /**
     * Performs the member's action.
     *
     * @param open Opens the member's menu out of the group.
     */
    internal abstract fun press(open: () -> Unit)
}

/**
 * Represents a button of a [QuvenGlassToolbarGroup].
 *
 * @param icon The button's glyph.
 * @param contentDescription The button's name.
 * @property onClick Invoked when the button is pressed.
 */
@Immutable
public class QuvenGlassToolbarItem(
    icon: Painter,
    contentDescription: String,
    public val onClick: () -> Unit,
) : QuvenGlassToolbarEntry(icon, contentDescription) {
    internal override val menu: (@Composable ColumnScope.() -> Unit)? get() = null

    internal override fun press(open: () -> Unit): Unit = onClick()
}

/**
 * A button of a [QuvenGlassToolbarGroup] that opens a menu. The group draws in as the menu grows out of the button, and is drawn out again as
 * the menu has gone back into it.
 *
 * @param icon The button's glyph.
 * @param contentDescription The button's name.
 * @property entries The menu's entries, as those of a [QuvenGlassDropdown].
 */
@Immutable
public class QuvenGlassToolbarMenu(
    icon: Painter,
    contentDescription: String,
    public val entries: @Composable ColumnScope.() -> Unit,
) : QuvenGlassToolbarEntry(icon, contentDescription) {
    internal override val menu: (@Composable ColumnScope.() -> Unit) get() = entries

    internal override fun press(open: () -> Unit): Unit = open()
}

/**
 * Draws a group of toolbar buttons on one capsule of glass, as Apple's toolbars group their items: a single button
 * stands in a circle, more share a capsule. A press on any of them swells the whole capsule as a glass button swells and
 * lights it around the finger, so that it joins a neighbouring group it comes close to inside the same
 * [QuvenGlassContainer]. Lay groups out in a row, [QuvenGlassToolbarGap] apart, inside a container whose spacing is
 * [QuvenGlassToolbarJoin].
 *
 * A [QuvenGlassToolbarMenu] needs the [QuvenGlassMenuHost] the screen provides through [LocalQuvenGlassMenuHost].
 *
 * @param items The members, from the start.
 * @param modifier Modifier applied to the capsule.
 * @param style The material.
 * @param ink The colour of the glyphs.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced.
 * @param place Where the toolbar stands.
 */
@Composable
public fun QuvenGlassToolbarGroup(
    items: List<QuvenGlassToolbarEntry>,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    ink: Color = Color.White,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    place: QuvenGlassToolbarPlace = QuvenGlassToolbarPlace.Top,
) {
    require(items.isNotEmpty()) { "A toolbar group holds at least one item." }
    val material = remember(style) { style.forToolbarItems() }
    val capsule: @Composable (Modifier, (Int) -> Unit) -> Unit = { standing, onPress -> ToolbarCapsule(items, place, onPress, standing, material, ink, backdrop, reduceMotion) }
    if (items.none { it.menu != null }) {
        capsule(modifier) { items[it].press(open = {}) }
        return
    }
    var opened by remember { mutableIntStateOf(0) }
    val direction = LocalLayoutDirection.current
    QuvenGlassMenuBox(
        menu = { items.getOrNull(opened)?.menu?.invoke(this) },
        face = { ToolbarGlyphs(items, place, ink) },
    ) {
        // The menu's glass replaces the group's while it is shown.
        capsule(modifier.menuAnchor().graphicsLayer { alpha = if (isMenuShown) 0f else 1f }) { index ->
            items[index].press(open = {
                opened = index
                menuState.seat = if (items.size == 1) null else placeInGroup(index, items.size, place).let { if (direction == LayoutDirection.Ltr) it else 1f - it }
                openMenu()
            })
        }
    }
}

/** Draws the capsule of a group, whose members tell their place as they are pressed. */
@Composable
private fun ToolbarCapsule(
    items: List<QuvenGlassToolbarEntry>,
    place: QuvenGlassToolbarPlace,
    onPress: (Int) -> Unit,
    modifier: Modifier,
    material: QuvenGlassStyle,
    ink: Color,
    backdrop: QuvenGlassBackdrop?,
    reduceMotion: Boolean,
) {
    val presses = remember { MutableInteractionSource() }
    GlassButton(
        onClick = null,
        modifier = modifier.size(groupWidth(items.size, place), place.side),
        material = material,
        ink = ink,
        backdrop = backdrop,
        reduceMotion = reduceMotion,
        interactionSource = presses,
    ) { shownInk ->
        ToolbarGlyphs(items, place, shownInk) { index ->
            Modifier
                .semantics { contentDescription = items[index].contentDescription }
                .clickable(interactionSource = presses, indication = null, role = Role.Button) { onPress(index) }
        }
    }
}

/** Draws the glyphs of a group where its members stand, each in a box taking [modifierOf] its place. */
@Composable
private fun ToolbarGlyphs(items: List<QuvenGlassToolbarEntry>, place: QuvenGlassToolbarPlace, ink: Color, modifierOf: (Int) -> Modifier = { Modifier }) {
    Row(Modifier.size(groupWidth(items.size, place), place.side).padding(horizontal = endInset(items.size)), Arrangement.SpaceBetween) {
        items.forEachIndexed { index, item ->
            Box(Modifier.size(place.side).then(modifierOf(index)), contentAlignment = Alignment.Center) {
                Image(item.icon, contentDescription = null, colorFilter = ColorFilter.tint(ink), modifier = Modifier.size(ToolbarGlyph))
            }
        }
    }
}

/**
 * Returns the width of a toolbar capsule holding [count] buttons, as Apple sizes them: a circle for one, and buttons 54 dp apart for more.
 *
 * @param count The number of buttons.
 * @param place Where the toolbar stands.
 * @return The width.
 */
internal fun groupWidth(count: Int, place: QuvenGlassToolbarPlace = QuvenGlassToolbarPlace.Top): Dp = place.side + endInset(count) * 2 + ToolbarItemStep * (count - 1)

/**
 * Returns where the middle of a button stands along its group.
 *
 * @param index The button's place, from the start.
 * @param count The number of buttons.
 * @param place Where the toolbar stands.
 * @return The place, as a share of the group's width.
 */
internal fun placeInGroup(index: Int, count: Int, place: QuvenGlassToolbarPlace = QuvenGlassToolbarPlace.Top): Float =
    (endInset(count) + place.side / 2 + ToolbarItemStep * index) / groupWidth(count, place)

// The padding of a capsule at either end; a circle has none.
private fun endInset(count: Int): Dp = if (count == 1) 0.dp else SharedEndInset

/** The room between two toolbar groups standing side by side. */
public val QuvenGlassToolbarGap: Dp = 10.6.dp

/**
 * The spacing a container of toolbar groups joins them at, so that only a swollen group reaches its neighbour: a
 * container's surfaces flow into one another once less than half its spacing apart, which the 10.6 between two groups at
 * rest never are and a group swollen by a press is.
 */
public val QuvenGlassToolbarJoin: Dp = 16.dp

// A 26 dp icon draws the glyph at the symbol's size.
private val ToolbarItemStep = 54.dp

private val SharedEndInset = 1.5.dp
private val ToolbarGlyph = 24.dp
