package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.QuvenGlassBadgedBox
import tv.quven.glass.QuvenGlassSegmentedTrack
import tv.quven.glass.QuvenGlassStyle
import tv.quven.glass.QuvenGlassTrackFeel
import tv.quven.glass.quvenEvenInk
import tv.quven.glass.quvenGlassInk
import tv.quven.glass.quvenGlassLabel

/**
 * A tab of the bench's bar.
 *
 * @property name The tab's name.
 * @property glyph The name of its glyph.
 */
internal data class BenchTab(val name: String, val glyph: String)

/** The bench's tab bar: its tabs and where the iPhone stands them. */
internal object BenchTabs {
    /** The tabs, in order. */
    val Entries = listOf(BenchTab("Home", "home"), BenchTab("Films", "play"), BenchTab("Saved", "heart"), BenchTab("More", "more"))

    /** The size of a tab's face. */
    val Face = DpSize(102.4.dp, 54.dp)

    /** The room between two faces, which overlap. */
    val Gap = (-13.2).dp

    /** The room between the faces and the bar's edge. */
    val Inset = 4.dp

    /** The bar's height. */
    val Height: Dp = Face.height + Inset * 2

    /** The bar's width. */
    val Width: Dp = Face.width * Entries.size + Gap * (Entries.size - 1) + Inset * 2

    /**
     * Returns where the glyph of a tab stands in the bar.
     *
     * @param index The tab's place.
     * @return The glyph's centre, from the bar's top start corner.
     */
    fun glyphCentre(index: Int): DpOffset = DpOffset(Inset + (Face.width + Gap) * index + Face.width / 2, GlyphMiddle)

    private val GlyphMiddle = 24.dp
}

/** Draws the tab bar over the picture, its first tab held, with [badges] by the place of the tab that carries them. */
@Composable
internal fun BoxScope.BenchTabBar(badges: Map<Int, String> = emptyMap()) {
    var held by remember { mutableIntStateOf(0) }
    BenchTabTrack(held, { held = it }, Modifier.align(Alignment.BottomCenter).padding(bottom = 21.dp), badges)
}

// The words of an iPad's bar: the chosen one heavier, the others a little smaller.
private val TopChosen = BenchText.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
private val TopOther = BenchText.copy(fontSize = 16.5.sp, fontWeight = FontWeight.Medium)

/** Draws the tab bar where an iPad stands it, at the top of the window: words alone, each tab as wide as its own. */
@Composable
internal fun BoxScope.BenchTopTabs() = LowTabs(
    widths = listOf(78.5.dp, 73.5.dp, 80.dp, 72.5.dp),
    feel = QuvenGlassTrackFeel.TopTabBar,
    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
) { tab, chosen, ink ->
    BasicText(tab.name, Modifier.align(Alignment.Center), style = (if (chosen) TopChosen else TopOther).copy(color = ink).quvenEvenInk())
}

// The words of an iPhone's bar with the phone on its side.
private val SideChosen = BenchText.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
private val SideOther = BenchText.copy(fontSize = 12.sp)

/** Draws the tab bar as an iPhone on its side has it, at the foot of the window: each glyph beside its word. */
@Composable
internal fun BoxScope.BenchSideTabs() = LowTabs(
    widths = listOf(84.67.dp, 81.dp, 86.33.dp, 80.67.dp),
    feel = QuvenGlassTrackFeel.CompactTabBar,
    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
    gap = 4.dp,
) { tab, chosen, ink ->
    Row(Modifier.align(Alignment.CenterStart).padding(start = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BenchTabGlyph(tab, ink)
        BasicText(tab.name, style = (if (chosen) SideChosen else SideOther).copy(color = ink).quvenEvenInk())
    }
}

/** Draws a bar 44 dp tall whose tabs are as wide as what each shows, its first tab held. */
@Composable
private fun LowTabs(widths: List<Dp>, feel: QuvenGlassTrackFeel, modifier: Modifier, gap: Dp = 0.dp, face: @Composable BoxScope.(tab: BenchTab, chosen: Boolean, ink: Color) -> Unit) {
    var held by remember { mutableIntStateOf(0) }
    QuvenGlassSegmentedTrack(
        options = BenchTabs.Entries,
        held = held,
        optionSize = DpSize(widths.first(), 36.dp),
        modifier = modifier,
        gap = gap,
        inset = BenchTabs.Inset,
        onDraggedTo = { held = BenchTabs.Entries.indexOf(it) },
        feel = feel,
        optionWidth = { widths[BenchTabs.Entries.indexOf(it)] },
    ) { tab, chosen ->
        val index = BenchTabs.Entries.indexOf(tab)
        val choose = Modifier.selectable(chosen, interactionSource = null, indication = null, role = Role.Tab) { held = index }
        Box(Modifier.fillMaxSize().then(choose).tabInk(chosen)) { face(tab, chosen, if (chosen) SystemBlue else Color.White) }
    }
}

/** Draws the tabs on their glass. */
@Composable
internal fun BenchTabTrack(held: Int, onHold: (Int) -> Unit, modifier: Modifier = Modifier, badges: Map<Int, String> = emptyMap()) {
    QuvenGlassSegmentedTrack(
        options = BenchTabs.Entries,
        held = held,
        optionSize = BenchTabs.Face,
        modifier = modifier,
        inset = BenchTabs.Inset,
        gap = BenchTabs.Gap,
        onDraggedTo = { onHold(BenchTabs.Entries.indexOf(it)) },
    ) { tab, chosen ->
        val index = BenchTabs.Entries.indexOf(tab)
        val choose = Modifier.selectable(chosen, interactionSource = null, indication = null, role = Role.Tab) { onHold(index) }
        BenchTabFace(tab, chosen, choose, badges[index])
    }
}

/** Draws the faces where the bar stands them while it folds, the held one on its platter and without its glyph. */
@Composable
internal fun RowScope.BenchTabFaces(held: Int) {
    Row(Modifier.weight(1f).fillMaxHeight().padding(BenchTabs.Inset), Arrangement.spacedBy(BenchTabs.Gap)) {
        BenchTabs.Entries.forEachIndexed { index, tab ->
            val chosen = index == held
            Box(Modifier.weight(1f).fillMaxHeight().then(if (chosen) Modifier.background(QuvenGlassStyle.Standard.platter, CircleShape) else Modifier)) {
                BenchTabFace(tab, chosen, glyph = Modifier.alpha(if (chosen) 0f else 1f))
            }
        }
    }
}

// The ink of a tab's glyph and words on the glass, a badge left as it is.
private fun Modifier.tabInk(chosen: Boolean): Modifier = if (chosen) quvenGlassInk() else quvenGlassLabel()

@Composable
private fun BenchTabFace(tab: BenchTab, chosen: Boolean, modifier: Modifier = Modifier, badge: String? = null, glyph: Modifier = Modifier) {
    val ink = if (chosen) SystemBlue else Color.White
    Column(Modifier.fillMaxSize().then(modifier), Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        QuvenGlassBadgedBox(badge, textStyle = BenchText) { BenchTabGlyph(tab, ink, glyph.tabInk(chosen)) }
        BasicText(tab.name, Modifier.tabInk(chosen), style = BenchText.copy(color = ink, fontSize = 10.sp, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium, letterSpacing = (-0.07).sp).quvenEvenInk())
    }
}

/** Draws the glyph of [tab]. */
@Composable
internal fun BenchTabGlyph(tab: BenchTab, ink: Color, modifier: Modifier = Modifier) = Box(modifier.size(25.dp)) { BenchGlyph(tab.glyph, 25.dp, ink) }
