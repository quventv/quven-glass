package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import tv.quven.glass.QuvenGlassContextMenuBox
import tv.quven.glass.QuvenGlassMenuBox
import tv.quven.glass.QuvenGlassMenuChoice
import tv.quven.glass.QuvenGlassMenuChoices
import tv.quven.glass.QuvenGlassMenuDivider
import tv.quven.glass.QuvenGlassMenuItem
import tv.quven.glass.QuvenGlassSubmenu
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.QuvenGlassToolbarMenu

@Composable
internal fun BenchMenus() {
    var order by remember { mutableIntStateOf(1) }
    var ascending by remember { mutableStateOf(true) }
    val orders = listOf("Title", "Year", "Added")
    MenuDisc("list", Modifier.at(24, 90)) {
        Entry("Collection", "list")
        Entry("Favorites", "heart")
        Entry("Saved", "bookmark")
    }
    MenuDisc("more", Modifier.at(340, 90)) {
        QuvenGlassMenuChoices(orders, orders[order], label = { it }, onSelect = { order = orders.indexOf(it) })
        QuvenGlassMenuDivider()
        QuvenGlassMenuChoice("Ascending", ascending, { ascending = !ascending }, role = Role.Checkbox)
        QuvenGlassMenuDivider()
        Entry("Share", "share")
        QuvenGlassMenuItem("Unavailable", {}, icon = benchGlyph("info"), enabled = false)
        QuvenGlassMenuItem("Remove", {}, icon = benchGlyph("trash"), destructive = true)
    }
    MenuDisc("moon", Modifier.at(24, 440)) {
        QuvenGlassMenuItem("15 minutes", {})
        QuvenGlassMenuItem("30 minutes", {})
        QuvenGlassMenuItem("End of chapter", {})
        QuvenGlassMenuItem("Off", {}, destructive = true)
    }
    MenuDisc("plus", Modifier.at(24, 800)) {
        Entry("Collection", "list")
        Entry("Message", "mail")
        Entry("Order", "star")
    }
    MenuDisc("info", Modifier.at(340, 440)) {
        Entry("Download", "bookmark")
        QuvenGlassSubmenu("Share", icon = benchGlyph("share")) {
            Entry("Message", "mail")
            Entry("Mail", "mail")
        }
    }
}

/** Menus at the screen's four corners, two that hang and two that rise, each with a menu inside it at another row. */
@Composable
internal fun BenchSubmenus() {
    MenuDisc("list", Modifier.at(24, 90)) { NestedEntries(at = 1, "Message", "Mail") }
    MenuDisc("more", Modifier.at(340, 90)) { NestedEntries(at = 3, "Message", "Mail", "Library", "Star") }
    MenuDisc("plus", Modifier.at(24, 800)) { NestedEntries(at = 1, "Message", "Mail") }
    MenuDisc("info", Modifier.at(340, 800)) { NestedEntries(at = 3, "Message", "Mail", "Library", "Star") }
}

// Places where the rules for a second menu part.
@Composable
internal fun BenchWideSubmenus() {
    MenuDisc("plus", Modifier.at(24, 640)) { NestedEntries(at = 1, "Message", "Mail", "Library", "Star") }
    MenuDisc("info", Modifier.at(440, 640)) { NestedEntries(at = 3, "Message", "Mail") }
    MenuDisc("more", Modifier.at(1090, 90)) { NestedEntries(at = 1, "Message", "Mail") }
}

@Composable
private fun NestedEntries(at: Int, vararg inside: String) {
    val rows = listOf("Collection" to "list", "Order" to "star", "Saved" to "bookmark")
    val glyphs = mapOf("Message" to "mail", "Mail" to "mail", "Library" to "list", "Star" to "star")
    for (place in 0..rows.size) {
        if (place == at) QuvenGlassSubmenu("Share", icon = benchGlyph("share")) { inside.forEach { Entry(it, glyphs.getValue(it)) } }
        rows.getOrNull(place)?.let { (name, icon) -> Entry(name, icon) }
    }
}

@Composable
private fun Entry(name: String, glyph: String) = QuvenGlassMenuItem(name, {}, icon = benchGlyph(glyph))

@Composable
private fun MenuDisc(glyph: String, modifier: Modifier, entries: @Composable ColumnScope.() -> Unit) {
    QuvenGlassMenuBox(menu = entries, face = { Box(Modifier.fillMaxSize(), Alignment.Center) { BenchGlyph(glyph, 24.dp, Color.White) } }) {
        Disc(glyph, 56.dp, 24.dp, modifier.menuAnchor(), shown = !isMenuShown, onClick = ::openMenu)
    }
}

@Composable
internal fun BenchContext() {
    Card(Color(0xFFFF9230), 24, 200)
    Card(Color(0xFF0091FF), 246, 560)
}

@Composable
private fun Card(colour: Color, x: Int, y: Int) {
    QuvenGlassContextMenuBox(
        menu = {
            Entry("Play", "play")
            Entry("Save", "bookmark")
            QuvenGlassMenuItem("Remove", {}, icon = benchGlyph("trash"), destructive = true)
        },
        onClick = {},
        modifier = Modifier.at(x, y),
    ) { Box(Modifier.size(150.dp, 200.dp).background(colour, RoundedCornerShape(14.dp))) }
}

// Where the iPhone's navigation bar stands its trailing group.
@Composable
internal fun BoxScope.BenchGroupMenu() {
    var chosen by remember { mutableIntStateOf(0) }
    QuvenGlassToolbarGroup(
        listOf(
            QuvenGlassToolbarMenu(barGlyph("share"), "Day") { repeat(4) { day -> QuvenGlassMenuChoice("Day ${day + 1}", selected = day == chosen, onClick = { chosen = day }) } },
            QuvenGlassToolbarItem(barGlyph("heart"), "Like") {},
        ),
        Modifier.align(Alignment.TopEnd).padding(top = 68.dp, end = 20.dp),
    )
}
