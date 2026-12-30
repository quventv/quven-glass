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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where a toolbar stands, which sizes its buttons.
 *
 * @property side The side of a button, and the height of its group.
 */
public enum class QuvenGlassToolbarPlace(internal val side: Dp) {
    /** Over the top of a page, as a navigation bar's buttons. */
    Top(44.dp),

    /** At the foot of a page, where a thumb reaches it: the buttons are larger. */
    Foot(48.dp),
}

/**
 * One member of a [QuvenGlassToolbarGroup]: a [QuvenGlassToolbarItem] acts, a [QuvenGlassToolbarMenu] opens.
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
     * Answers a press.
     *
     * @param open Opens the member's menu out of the group.
     */
    internal abstract fun press(open: () -> Unit)
}

/**
 * One button of a [QuvenGlassToolbarGroup].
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
 * A button of a [QuvenGlassToolbarGroup] that opens a menu. The menu grows out of the whole group, whose glyphs fade inside its glass, as
 * the menu of a grouped toolbar button does since iOS 27.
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
 * lights it towards white around the finger, so that it joins a neighbouring group it comes close to inside the same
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
    QuvenGlassMenuBox(
        menu = { items.getOrNull(opened)?.menu?.invoke(this) },
        face = { ToolbarGlyphs(items, place, ink) },
    ) {
        // The menu's glass stands in for the group while it is on screen.
        capsule(modifier.menuAnchor().graphicsLayer { alpha = if (isMenuShown) 0f else 1f }) { index ->
            items[index].press(open = {
                opened = index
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

// The room a capsule keeps before its first button and after its last; a circle is its one button.
private fun endInset(count: Int): Dp = if (count == 1) 0.dp else SharedEndInset

/** The room between two toolbar groups standing side by side, as Apple's toolbars part them. */
public val QuvenGlassToolbarGap: Dp = 13.dp

/**
 * The spacing a container of toolbar groups joins them at, so that only a swollen group reaches its neighbour: a
 * container's surfaces flow into one another once less than half its spacing apart, which the 13 between two groups at
 * rest never are and a group swollen by a press is.
 */
public val QuvenGlassToolbarJoin: Dp = 16.dp

// Measured on the system's toolbar on an iPhone and an iPad; a stock icon's glyph fills 20 of its 24, so a 26 dp icon
// stands as large as the system's symbols.
private val ToolbarItemStep = 54.dp

private val SharedEndInset = 1.5.dp
private val ToolbarGlyph = 24.dp
