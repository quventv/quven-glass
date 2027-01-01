package tv.quven.glass.sample

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.ceil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassActivityIndicator
import tv.quven.glass.QuvenGlassActivityIndicatorSize
import tv.quven.glass.QuvenGlassAlert
import tv.quven.glass.QuvenGlassAlertAction
import tv.quven.glass.QuvenGlassAlertRole
import tv.quven.glass.QuvenGlassButton
import tv.quven.glass.QuvenGlassButtonSize
import tv.quven.glass.QuvenGlassCircularGauge
import tv.quven.glass.QuvenGlassConfirmationDialog
import tv.quven.glass.QuvenGlassContextMenuBox
import tv.quven.glass.QuvenGlassDatePicker
import tv.quven.glass.QuvenGlassDisclosureGroup
import tv.quven.glass.QuvenGlassGauge
import tv.quven.glass.QuvenGlassGaugeStyle
import tv.quven.glass.QuvenGlassIconButton
import tv.quven.glass.QuvenGlassMenuBox
import tv.quven.glass.QuvenGlassMenuChoice
import tv.quven.glass.QuvenGlassMenuChoices
import tv.quven.glass.QuvenGlassMenuDivider
import tv.quven.glass.QuvenGlassMenuItem
import tv.quven.glass.QuvenGlassPageControl
import tv.quven.glass.QuvenGlassPopover
import tv.quven.glass.QuvenGlassProgressBar
import tv.quven.glass.QuvenGlassPullToRefresh
import tv.quven.glass.QuvenGlassScrollEdgeStyle
import tv.quven.glass.QuvenGlassSegmentedControl
import tv.quven.glass.QuvenGlassSheet
import tv.quven.glass.QuvenGlassSheetDetent
import tv.quven.glass.QuvenGlassSlider
import tv.quven.glass.QuvenGlassStepper
import tv.quven.glass.QuvenGlassStyle
import tv.quven.glass.QuvenGlassSubmenu
import tv.quven.glass.QuvenGlassSwipeAction
import tv.quven.glass.QuvenGlassSwipeActions
import tv.quven.glass.QuvenGlassSwitch
import tv.quven.glass.QuvenGlassTextField
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.QuvenGlassToolbarMenu
import tv.quven.glass.QuvenGlassWheelPicker
import tv.quven.glass.quvenEvenInk
import tv.quven.glass.quvenGlassAnchor
import tv.quven.glass.quvenLiquidGlass
import tv.quven.glass.rememberQuvenGlassMorphState

/** The scenes of the bench by name, each control where the iOS reference's bench places the system's. */
private val Scenes: Map<String, @Composable BoxScope.() -> Unit> = mapOf(
    "bare" to {},
    "glass" to { BenchGlass(QuvenGlassStyle.Standard) },
    "reach" to { BenchReach() },
    "translucent" to { BenchGlass(QuvenGlassStyle.Standard.withOpacity(0f)) },
    "opaque" to { BenchGlass(QuvenGlassStyle.Standard.withOpacity(1f)) },
    "clear" to { BenchGlass(QuvenGlassStyle.Clear) },
    "tinted" to { BenchGlass(QuvenGlassStyle.Standard.tinted(Accent)) },
    "buttons" to { BenchButtons() },
    "values" to { BenchValues() },
    "fields" to { BenchFields() },
    "across" to { BenchAcross() },
    "wheel" to { BenchWheel() },
    "calendar" to { BenchCalendar() },
    "menus" to { BenchMenus() },
    "submenus" to { BenchSubmenus() },
    "submenus-wide" to { BenchWideSubmenus() },
    "groupmenu" to { BenchGroupMenu() },
    "context" to { BenchContext() },
    "dialogs" to { BenchDialogs(listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)) },
    "tall" to { BenchDialogs(listOf(QuvenGlassSheetDetent.Large)) },
    "asks" to { BenchAsks() },
    "presses" to { BenchPresses() },
    "interactive" to { BenchInteractive() },
    "tints" to { BenchTints() },
    "heights" to { BenchHeights() },
    "tabs" to { BenchTabBar() },
    "tabs-top" to { BenchTopTabs() },
    "tabs-side" to { BenchSideTabs() },
    "bars" to { BenchBars(PhoneBar) },
    "bars-top" to { BenchBars(TabletBar) },
    "list" to { BenchList() },
    "joins" to { BenchJoins() },
    "edges-soft" to { BenchEdges(QuvenGlassScrollEdgeStyle.Soft) },
    "edges-hard" to { BenchEdges(QuvenGlassScrollEdgeStyle.Hard) },
    "edges-soft-top" to { BenchEdges(QuvenGlassScrollEdgeStyle.Soft, PagePlaces.Tablet) },
    "edges-hard-top" to { BenchEdges(QuvenGlassScrollEdgeStyle.Hard, PagePlaces.Tablet) },
    "folding" to { BenchFolding() },
    "footgroups" to { BenchFootGroups() },
    "sidebar" to { BenchSidebar() },
    "badges" to { BenchTabBar(badges = mapOf(1 to "3", 2 to "12")) },
)

/** Draws the scene of the bench named [scene]. */
@Composable
internal fun BenchScene(scene: String) {
    Box(Modifier.fillMaxSize(), content = checkNotNull(Scenes[scene]) { "No scene is named $scene." })
}

private fun Modifier.at(x: Float, y: Float): Modifier = offset(x.dp, y.dp).wrapContentSize(Alignment.TopStart, unbounded = true)

internal fun Modifier.at(x: Int, y: Int): Modifier = at(x.toFloat(), y.toFloat())

// Panels of four heights across the page, for how far each gathers the light beside it.
@Composable
private fun BenchReach() {
    listOf(60 to 100, 180 to 140, 340 to 200, 560 to 260).forEach { (y, height) ->
        Glass(QuvenGlassStyle.Standard, RoundedCornerShape(28.dp), DpSize(372.dp, height.dp), 24, y)
    }
}

@Composable
private fun BenchGlass(style: QuvenGlassStyle) {
    val disc: @Composable (Int, Int, Int) -> Unit = { side, x, y -> Glass(style, CircleShape, DpSize(side.dp, side.dp), x, y) }
    disc(36, 24, 90)
    disc(51, 84, 82)
    disc(70, 159, 73)
    disc(100, 253, 58)
    Glass(style, CircleShape, DpSize(240.dp, 62.dp), 24, 190)
    disc(62, 290, 190)
    Glass(style, RoundedCornerShape(28.dp), DpSize(372.dp, 170.dp), 24, 282)
    Glass(style, CircleShape, DpSize(372.dp, 48.dp), 24, 482)
    disc(140, 24, 560)
    Glass(style, RoundedCornerShape(20.dp), DpSize(190.dp, 140.dp), 200, 560)
    Glass(style, CircleShape, DpSize(150.dp, 34.dp), 24, 740)
    Glass(style, CircleShape, DpSize(110.dp, 28.dp), 200, 743)
    disc(44, 340, 735)
}

@Composable
private fun Glass(style: QuvenGlassStyle, shape: Shape, size: DpSize, x: Int, y: Int) {
    Box(Modifier.offset(x.dp, y.dp).size(size).quvenLiquidGlass(LocalQuvenGlassBackdrop.current, style, shape))
}

@Composable
private fun BenchButtons() {
    val play = benchGlyph("play")
    val heart = benchGlyph("heart")
    QuvenGlassButton({}, "Mini", Modifier.at(24, 90), size = QuvenGlassButtonSize.Mini, textStyle = BenchText)
    QuvenGlassButton({}, "Small", Modifier.at(110, 90), size = QuvenGlassButtonSize.Small, textStyle = BenchText)
    QuvenGlassButton({}, "Regular", Modifier.at(210, 86), textStyle = BenchText)
    QuvenGlassButton({}, "Large", Modifier.at(24, 140), size = QuvenGlassButtonSize.Large, textStyle = BenchText)
    QuvenGlassButton({}, "Extra large", Modifier.at(150, 140), size = QuvenGlassButtonSize.Large, textStyle = BenchText)
    QuvenGlassButton({}, "Play", Modifier.at(24, 220), icon = play, textStyle = BenchText)
    QuvenGlassIconButton({}, heart, "Like", Modifier.at(140, 220))
    QuvenGlassIconButton({}, heart, "Like", Modifier.at(210, 220), circular = true)
    QuvenGlassButton({}, "Disabled", Modifier.at(270, 220), enabled = false, textStyle = BenchText)
    QuvenGlassButton({}, "Buy", Modifier.at(24, 290), tint = SystemBlue, textStyle = BenchText)
    QuvenGlassButton({}, "Play", Modifier.at(100, 290), icon = play, tint = Accent, textStyle = BenchText)
    QuvenGlassButton({}, "Delete", Modifier.at(220, 290), tint = SystemRed, textStyle = BenchText)
    QuvenGlassButton({}, "Large", Modifier.at(24, 344), size = QuvenGlassButtonSize.Large, tint = SystemBlue, textStyle = BenchText)
    QuvenGlassButton({}, "Disabled", Modifier.at(140, 344), size = QuvenGlassButtonSize.Large, tint = SystemBlue, enabled = false, textStyle = BenchText)
    Disc("play", 46.dp, 20.dp, Modifier.at(24, 430))
    Disc("heart", 56.dp, 24.dp, Modifier.at(100, 425))
    Disc("share", 69.dp, 28.dp, Modifier.at(190, 418))
}

@Composable
private fun Disc(glyph: String, diameter: Dp, size: Dp, modifier: Modifier = Modifier, shown: Boolean = true, onClick: () -> Unit = {}) {
    QuvenGlassButton(onClick, modifier.size(diameter).graphicsLayer { alpha = if (shown) 1f else 0f }) { ink -> BenchGlyph(glyph, size, ink) }
}

@Composable
private fun BenchValues() {
    var on by remember { mutableStateOf(true) }
    var off by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0.4f) }
    var stars by remember { mutableFloatStateOf(3f) }
    var segment by remember { mutableIntStateOf(1) }
    var count by remember { mutableIntStateOf(3) }
    var page by remember { mutableIntStateOf(1) }
    QuvenGlassSwitch(on, { on = it }, Modifier.at(24, 80))
    QuvenGlassSwitch(off, { off = it }, Modifier.at(110, 80))
    QuvenGlassSwitch(true, {}, Modifier.at(196, 80), enabled = false)
    Box(Modifier.offset(24.dp, 130.dp).width(372.dp)) { QuvenGlassSlider(level, { level = it }) }
    Box(Modifier.offset(24.dp, 180.dp).width(372.dp)) { QuvenGlassSlider(stars, { stars = it }, valueRange = 0f..5f, steps = 4) }
    // The library's control keeps 8 of room above and below its track for the finger.
    BenchSegments(segment, { segment = it }, Modifier.at(24, 232), 372.dp)
    QuvenGlassStepper({ count-- }, { count++ }, "Fewer", "More", Modifier.at(24, 300))
    Box(Modifier.offset(150.dp, 300.dp).size(160.dp, 30.dp), contentAlignment = Alignment.Center) { QuvenGlassPageControl(5, page, { page = it }) }
    Box(Modifier.offset(24.dp, 356.dp).width(372.dp)) { QuvenGlassProgressBar({ 0.4f }) }
    Box(Modifier.offset(24.dp, 376.dp).width(372.dp)) { QuvenGlassProgressBar({ 0.7f }, color = Accent) }
    Box(Modifier.offset(24.dp, 410.dp).width(372.dp)) { QuvenGlassGauge(0.4f, label = "Disk", valueLabel = "40%", textStyle = BenchText) }
    QuvenGlassCircularGauge(0.4f, "40", Modifier.at(24, 500), label = "CPU", textStyle = BenchText)
    QuvenGlassCircularGauge(0.7f, "70", Modifier.at(110, 500), style = QuvenGlassGaugeStyle.Capacity, textStyle = BenchText)
}

@Composable
private fun BenchSegments(held: Int, onHold: (Int) -> Unit, modifier: Modifier, width: Dp) {
    val names = listOf("Titles", "Actors", "Places")
    QuvenGlassSegmentedControl(names, held, { onHold(names.indexOf(it)) }, modifier, optionWidth = width / 3 - 4.dp) { name, _ ->
        BasicText(name, style = BenchText.copy(color = Color.White, fontSize = 13.sp).quvenEvenInk())
    }
}

@Composable
private fun BoxScope.BlackPage() = Box(Modifier.matchParentSize().background(Color.Black))

@Composable
private fun BoxScope.BenchFields() {
    var empty by remember { mutableStateOf("") }
    var full by remember { mutableStateOf("Living room") }
    var closed by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(true) }
    BlackPage()
    BenchField(90, empty) { empty = it }
    BenchField(140, full) { full = it }
    Box(Modifier.offset(24.dp, 200.dp).width(372.dp)) { QuvenGlassDisclosureGroup("Advanced", closed, { closed = it }, textStyle = BenchText) {} }
    Box(Modifier.offset(24.dp, 260.dp).width(372.dp)) {
        QuvenGlassDisclosureGroup("General", open, { open = it }, textStyle = BenchText) { BasicText("Shown", style = BenchText.copy(color = Color.White, fontSize = 17.sp).quvenEvenInk()) }
    }
    QuvenGlassActivityIndicator(Modifier.at(24, 360))
    QuvenGlassActivityIndicator(Modifier.at(80, 350), QuvenGlassActivityIndicatorSize.Large)
    QuvenGlassActivityIndicator(Modifier.at(150, 362), QuvenGlassActivityIndicatorSize.Small)
}

// A line of short words across a field, to see where along the window the menu of a selection stands.
@Composable
private fun BoxScope.BenchAcross() {
    var words by remember { mutableStateOf("one two six ten one two six ten one two") }
    BlackPage()
    BenchField(260, words) { words = it }
}

@Composable
private fun BenchField(y: Int, words: String, onChange: (String) -> Unit) =
    Box(Modifier.offset(24.dp, y.dp).width(372.dp)) { QuvenGlassTextField(words, onChange, "Server name", textStyle = BenchText) }

@Composable
private fun BoxScope.BenchWheel() {
    var hour by remember { mutableIntStateOf(7) }
    BlackPage()
    Box(Modifier.offset(60.dp, 100.dp).width(300.dp)) { QuvenGlassWheelPicker((0..23).toList(), hour, { hour = it }, textStyle = BenchText) }
}

@Composable
private fun BoxScope.BenchCalendar() {
    // The day the iPhone's capture was taken, which it marks.
    var day by remember { mutableStateOf(LocalDate.of(2026, 12, 17)) }
    BlackPage()
    Box(Modifier.offset(40.dp, 100.dp).width(340.dp)) { QuvenGlassDatePicker(day, { day = it }, "Previous", "Next", today = LocalDate.of(2026, 12, 30), textStyle = BenchText) }
}

@Composable
private fun BenchMenus() {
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
private fun BenchSubmenus() {
    MenuDisc("list", Modifier.at(24, 90)) { NestedEntries(at = 1, "Message", "Mail") }
    MenuDisc("more", Modifier.at(340, 90)) { NestedEntries(at = 3, "Message", "Mail", "Library", "Star") }
    MenuDisc("plus", Modifier.at(24, 800)) { NestedEntries(at = 1, "Message", "Mail") }
    MenuDisc("info", Modifier.at(340, 800)) { NestedEntries(at = 3, "Message", "Mail", "Library", "Star") }
}

// Where a tablet's window parts the rules that place a second menu: clear of the window's foot, short beside a tall one, and against its end.
@Composable
private fun BenchWideSubmenus() {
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
private fun BenchContext() {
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

// Confirmations that say no more than their title: a short one beside its button, a long one and one of two actions.
@Composable
private fun BenchAsks() {
    BenchAsk("Short", 24, "Remove?", "Remove")
    BenchAsk("Long", 150, "Remove this collection and every title it holds?", "Remove")
    BenchAsk("Two", 280, "Remove this collection?", "Remove", "Remove with files")
}

@Composable
private fun BenchAsk(name: String, x: Int, title: String, vararg actions: String) {
    var asks by remember { mutableStateOf(false) }
    val asking = rememberQuvenGlassMorphState()
    Opener(name, Modifier.at(x, 90).quvenGlassAnchor(asking)) { asks = true }
    QuvenGlassConfirmationDialog(
        state = asking,
        expanded = asks,
        title = title,
        actions = actions.map { QuvenGlassAlertAction(it, { asks = false }, QuvenGlassAlertRole.Destructive) },
        onDismissRequest = { asks = false },
        textStyle = BenchText,
    )
}

@Composable
private fun BenchDialogs(detents: List<QuvenGlassSheetDetent>) {
    var alert by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    var popover by remember { mutableStateOf(false) }
    val point = rememberQuvenGlassMorphState()
    val asking = rememberQuvenGlassMorphState()
    Opener("Alert", Modifier.at(24, 90)) { alert = true }
    Opener("Confirm", Modifier.at(150, 90).quvenGlassAnchor(asking)) { confirmation = true }
    Opener("Sheet", Modifier.at(280, 90)) { sheet = true }
    Opener("Popover", Modifier.at(150, 440).quvenGlassAnchor(point)) { popover = true }
    if (alert) {
        QuvenGlassAlert(
            title = "Remove this collection?",
            message = "Its titles stay in the library.",
            actions = listOf(
                QuvenGlassAlertAction("Cancel", { alert = false }, QuvenGlassAlertRole.Cancel),
                QuvenGlassAlertAction("Remove", { alert = false }, QuvenGlassAlertRole.Destructive),
            ),
            onDismissRequest = { alert = false },
        )
    }
    QuvenGlassConfirmationDialog(
        state = asking,
        expanded = confirmation,
        title = "Remove this collection?",
        actions = listOf(QuvenGlassAlertAction("Remove", { confirmation = false }, QuvenGlassAlertRole.Destructive)),
        onDismissRequest = { confirmation = false },
        message = "Its titles stay in the library.",
        textStyle = BenchText,
    )
    if (sheet) {
        QuvenGlassSheet(onDismissRequest = { sheet = false }, detents = detents) {
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText("Sheet", style = BenchText.copy(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold).quvenEvenInk())
                BasicText("Drag it up to full height.", style = BenchText.copy(color = Secondary, fontSize = 17.sp).quvenEvenInk())
            }
        }
    }
    QuvenGlassPopover(point, popover, { popover = false }, Modifier.width(280.dp)) {
        Column(Modifier.padding(start = 18.dp, top = 18.67.dp, end = 20.dp, bottom = 20.dp).fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            // As wide as its longest line, which is how wide SwiftUI draws a text that wraps.
            Column(Modifier.width(174.dp), Arrangement.spacedBy(10.dp)) {
                BasicText("Popover", style = BenchText.copy(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold).quvenEvenInk())
                BasicText("A panel that points at its control.", style = BenchText.copy(color = Secondary, fontSize = 17.sp).quvenEvenInk())
            }
        }
    }
}

@Composable
private fun Opener(name: String, modifier: Modifier, onClick: () -> Unit) =
    QuvenGlassButton(onClick, name, modifier, size = QuvenGlassButtonSize.Large, textStyle = BenchText)

@Composable
private fun BenchPresses() {
    var on by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0.4f) }
    var segment by remember { mutableIntStateOf(0) }
    Disc("heart", 56.dp, 24.dp, Modifier.at(40, 100))
    QuvenGlassButton({}, "Large", Modifier.at(180, 100), size = QuvenGlassButtonSize.Large, textStyle = BenchText)
    QuvenGlassButton({}, "Buy", Modifier.at(180, 200), size = QuvenGlassButtonSize.Large, tint = Accent, textStyle = BenchText)
    QuvenGlassSwitch(on, { on = it }, Modifier.at(40, 300))
    Box(Modifier.offset(40.dp, 380.dp).width(340.dp)) { QuvenGlassSlider(level, { level = it }) }
    BenchSegments(segment, { segment = it }, Modifier.at(40, 452), 340.dp)
    Glass(QuvenGlassStyle.Standard.interactive(), RoundedCornerShape(28.dp), DpSize(340.dp, 160.dp), 40, 560)
}

// Interactive glass of five sizes.
@Composable
private fun BenchInteractive() = listOf(
    DpRect(40.dp, 100.dp, 140.dp, 160.dp),
    DpRect(180.dp, 100.dp, 340.dp, 200.dp),
    DpRect(40.dp, 230.dp, 280.dp, 360.dp),
    DpRect(40.dp, 390.dp, 380.dp, 550.dp),
    DpRect(20.dp, 580.dp, 400.dp, 840.dp),
).forEach { piece -> Glass(QuvenGlassStyle.Standard.interactive(), RoundedCornerShape(28.dp), piece.size, piece.left.value.toInt(), piece.top.value.toInt()) }

// Long pieces of glass of seven heights, five interactive and two buttons, for how far the light about a finger reaches on each.
@Composable
private fun BenchHeights() {
    listOf(30, 40, 50, 62, 80).forEachIndexed { row, height ->
        Glass(QuvenGlassStyle.Standard.interactive(), RoundedCornerShape(28.dp), DpSize(380.dp, height.dp), 20, 80 + row * 90)
    }
    listOf(QuvenGlassButtonSize.Regular, QuvenGlassButtonSize.Large).forEachIndexed { row, size ->
        QuvenGlassButton({}, "", Modifier.at(20, 540 + row * 80).width(364.dp), size = size, textStyle = BenchText)
    }
}

// Prominent buttons of six tints, short and long.
@Composable
private fun BenchTints() = listOf(0xFF0A64E8, 0xFFC83228, 0xFF28A046, 0xFF808080, 0xFFC8A000, 0xFF301840).forEachIndexed { row, tint ->
    listOf(20 to 90.7.dp, 180 to 190.7.dp).forEach { (x, width) ->
        QuvenGlassButton({}, "Go", Modifier.at(x, 90 + row * 110).width(width), size = QuvenGlassButtonSize.Large, tint = Color(tint), textStyle = BenchText)
    }
}

/**
 * Where a navigation bar stands its buttons and its title.
 *
 * @property side The room between the buttons and the window's sides.
 * @property top The room above them.
 * @property apart The room between two groups.
 * @property title Where the title stands across.
 * @property titleStart The room before it, where it stands at the start.
 * @property titleTop The room above the title.
 */
private class BarPlaces(val side: Dp, val top: Dp, val apart: Dp, val title: Alignment, val titleStart: Dp, val titleTop: Dp)

private val PhoneBar = BarPlaces(side = 20.dp, top = 68.dp, apart = 10.6.dp, title = Alignment.TopStart, titleStart = 76.dp, titleTop = 80.dp)
private val TabletBar = BarPlaces(side = 10.dp, top = 10.dp, apart = 12.2.dp, title = Alignment.TopCenter, titleStart = 0.dp, titleTop = 22.dp)

@Composable
private fun BoxScope.BenchBars(places: BarPlaces) {
    Row(Modifier.align(Alignment.TopStart).padding(start = places.side, top = places.top, end = places.side).fillMaxWidth(), Arrangement.SpaceBetween) {
        QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(barGlyph("back"), "Back") {}))
        Row(horizontalArrangement = Arrangement.spacedBy(places.apart)) {
            QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(barGlyph("share"), "Share") {}, QuvenGlassToolbarItem(barGlyph("heart"), "Like") {}))
            QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(barGlyph("more"), "More") {}))
        }
    }
    BasicText(
        "Library",
        Modifier.align(places.title).padding(start = places.titleStart, top = places.titleTop),
        style = BenchText.copy(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold).quvenEvenInk(),
    )
}

// Where the iPhone's navigation bar stands its trailing group.
@Composable
private fun BoxScope.BenchGroupMenu() {
    var chosen by remember { mutableIntStateOf(0) }
    QuvenGlassToolbarGroup(
        listOf(
            QuvenGlassToolbarMenu(barGlyph("share"), "Day") { repeat(4) { day -> QuvenGlassMenuChoice("Day ${day + 1}", selected = day == chosen, onClick = { chosen = day }) } },
            QuvenGlassToolbarItem(barGlyph("heart"), "Like") {},
        ),
        Modifier.align(Alignment.TopEnd).padding(top = 68.dp, end = 20.dp),
    )
}

// A line of 17 pt and its padding, which the system rounds up to a pixel.
private val ListRow = 50.57.dp

@Composable
private fun BoxScope.BenchList() {
    var reading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BlackPage()
    QuvenGlassPullToRefresh(reading, { reading = true; scope.launch { delay(2000); reading = false } }, "Reading", Modifier.fillMaxSize().padding(top = 68.dp)) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(20) { row ->
                Box(Modifier.height(with(LocalDensity.current) { ceil(ListRow.toPx()).toDp() })) {
                    // Under the row, so it keeps its place as the row lifts.
                    Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp).fillMaxWidth().height(0.33.dp).background(Color(0xFF38383A)))
                    QuvenGlassSwipeActions(
                        listOf(QuvenGlassSwipeAction("Delete", SystemRed) {}, QuvenGlassSwipeAction("Share", Color(0xFF8E8E93)) {}),
                        textStyle = BenchText,
                    ) {
                        Box(Modifier.fillMaxSize().padding(start = 19.75.dp, bottom = 0.67.dp), Alignment.CenterStart) {
                            BasicText("Row ${row + 1}", style = BenchText.copy(color = Color.White, fontSize = 17.sp).quvenEvenInk())
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BenchGlyph(name: String, size: Dp, colour: Color) {
    androidx.compose.foundation.Image(benchGlyph(name), null, Modifier.size(size), colorFilter = ColorFilter.tint(colour))
}

/** Returns the glyph named in the file both benches read. */
@Composable
internal fun benchGlyph(name: String): Painter {
    val context = LocalContext.current
    return rememberVectorPainter(remember(name) { readGlyph(context, name) })
}

/** Returns a glyph with the room about it a toolbar's 26 dp ask for, so it stands as large as the system draws it there. */
@Composable
internal fun barGlyph(name: String): Painter {
    val context = LocalContext.current
    return rememberVectorPainter(remember(name) { readGlyph(context, name) })
}

private fun readGlyph(context: Context, name: String, room: Float = 0f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f + 2 * room, 24f + 2 * room).apply {
        addGroup(translationX = room, translationY = room)
        context.assets.open("glyphs.txt").bufferedReader().useLines { lines ->
            lines.filter { it.startsWith("$name|") }.forEach { line ->
                val (_, width, path) = line.split('|')
                val nodes = PathParser().parsePathString(path).toNodes()
                val stroke = width.toFloat()
                if (stroke == 0f) addPath(nodes, fill = SolidColor(Color.Black))
                else addPath(nodes, stroke = SolidColor(Color.Black), strokeLineWidth = stroke, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
        }
        clearGroup()
    }.build()

private val Accent = Color(0xFFE8540E)
internal val SystemBlue = Color(0xFF0091FF)
private val SystemRed = Color(0xFFFF4245)
private val Secondary = Color.White.copy(alpha = 0.6f)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Inter = FontFamily((1..9).map { step ->
    Font(R.font.inter_variable, FontWeight(step * 100), variationSettings = FontVariation.Settings(FontVariation.weight(step * 100)))
})

/** The face of the bench's words, the one the iOS bench hands the system's controls. */
internal val BenchText = TextStyle(fontFamily = Inter)
