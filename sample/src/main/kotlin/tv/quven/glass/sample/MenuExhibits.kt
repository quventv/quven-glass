package tv.quven.glass.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassContextMenuBox
import tv.quven.glass.QuvenGlassMenuBox
import tv.quven.glass.QuvenGlassMenuChoice
import tv.quven.glass.QuvenGlassMenuChoices
import tv.quven.glass.QuvenGlassMenuDivider
import tv.quven.glass.QuvenGlassMenuItem
import tv.quven.glass.QuvenGlassMenuTitle
import tv.quven.glass.QuvenGlassSubmenu
import tv.quven.glass.quvenLiquidGlass

/**
 * Draws the four kinds of menu: titled sections of glyphed rows, choices among other rows, a plain menu and one that
 * rises from the foot of the stage.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.MenusExhibit(tuning: SampleTuning) {
    var order by remember { mutableIntStateOf(1) }
    var ascending by remember { mutableStateOf(true) }
    MenuButton(Icons.Filled.Settings, "Library", tuning, Modifier.align(Alignment.TopStart)) { LibraryMenuEntries() }
    MenuButton(MoreHorizontal, "Options", tuning, Modifier.align(Alignment.TopEnd)) {
        QuvenGlassMenuTitle("Sort by")
        QuvenGlassMenuChoices(SortOrders, SortOrders[order], label = { it }, onSelect = { order = SortOrders.indexOf(it) })
        QuvenGlassMenuChoice("Ascending", selected = ascending, onClick = { ascending = !ascending }, role = Role.Checkbox)
        QuvenGlassMenuDivider()
        QuvenGlassMenuItem("Share", {}, icon = rememberVectorPainter(ShareUp))
        QuvenGlassMenuItem("Unavailable", {}, icon = rememberVectorPainter(Icons.Filled.Lock), enabled = false)
        QuvenGlassMenuItem("Remove", {}, icon = rememberVectorPainter(Trash), destructive = true)
    }
    MenuButton(MoonZzz, "Timer", tuning, Modifier.align(Alignment.CenterStart)) {
        QuvenGlassMenuItem("15 minutes", {})
        QuvenGlassMenuItem("30 minutes", {})
        QuvenGlassMenuItem("End of chapter", {})
        QuvenGlassMenuItem("Off", {}, destructive = true)
    }
    MenuButton(Icons.Filled.Add, "New", tuning, Modifier.align(Alignment.BottomStart)) {
        QuvenGlassMenuItem("Collection", {}, icon = rememberVectorPainter(Icons.AutoMirrored.Filled.List))
        QuvenGlassMenuItem("Message", {}, icon = rememberVectorPainter(Icons.Filled.Email))
        QuvenGlassMenuItem("Order", {}, icon = rememberVectorPainter(Icons.Filled.ShoppingCart))
    }
}

/**
 * Draws a button whose menu holds entries that open second menus, as the reference's menu holding submenus does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SubmenusExhibit(tuning: SampleTuning) {
    MenuButton(MoreHorizontal, "Options", tuning, Modifier.align(Alignment.TopEnd)) {
        QuvenGlassMenuItem("Download", {}, icon = rememberVectorPainter(ArrowDownCircle))
        QuvenGlassSubmenu("Share", icon = rememberVectorPainter(ShareUp)) {
            QuvenGlassMenuItem("Message", {}, icon = rememberVectorPainter(Icons.Filled.Email))
            QuvenGlassMenuItem("Mail", {}, icon = rememberVectorPainter(Icons.Filled.MailOutline))
        }
        QuvenGlassSubmenu("More", icon = rememberVectorPainter(EllipsisCircle)) {
            QuvenGlassMenuItem("First", {})
            QuvenGlassMenuItem("Second", {})
        }
    }
}

/**
 * Draws text on a panel of glass whose selection raises the menu of cut, copy and paste on glass, which the gallery's root
 * provides over the whole window, as the reference's text editor raises the system's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.TextMenuExhibit(tuning: SampleTuning) {
    var text by remember { mutableStateOf("Select a word of this text to raise the menu of cut, copy and paste.") }
    // The insets of the text: 16, then 5 and 8.
    CompositionLocalProvider(LocalTextSelectionColors provides SystemSelection) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = TextStyle(color = SampleColors.TextHigh, fontSize = 20.sp, fontFamily = BackdropFont),
            cursorBrush = SolidColor(SystemBlue),
            modifier = Modifier
                .align(Alignment.Center)
                .size(TextPanelWidth, 200.dp)
                .quvenLiquidGlass(LocalQuvenGlassBackdrop.current, tuning.style, RoundedCornerShape(28.dp), reduceMotion = tuning.reduceMotion)
                // The insets of the text: 16, then 5 and 8.
                .padding(horizontal = 21.dp, vertical = 24.dp),
        )
    }
}

/**
 * Draws two cards that lift out of the stage on a long press and open their menus beside them, as the reference lays
 * out Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.ContextMenuExhibit(tuning: SampleTuning) {
    val play = rememberVectorPainter(PlayFill)
    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        QuvenGlassContextMenuBox(
            menu = {
                QuvenGlassMenuItem("Play", {}, icon = play)
                QuvenGlassMenuItem("Details", {}, icon = rememberVectorPainter(InfoCircle))
                QuvenGlassMenuItem("Save", {}, icon = rememberVectorPainter(Bookmark))
                QuvenGlassMenuItem("Remove", {}, icon = rememberVectorPainter(Trash), destructive = true)
            },
            onClick = {},
            reduceMotion = tuning.reduceMotion,
        ) { SamplePosterCard(2) }
        QuvenGlassContextMenuBox(
            menu = {
                QuvenGlassMenuItem("Play", {}, icon = play)
                QuvenGlassMenuItem("Share", {}, icon = rememberVectorPainter(ShareUp))
            },
            onClick = {},
            reduceMotion = tuning.reduceMotion,
            preview = { PosterPreview(6) },
        ) { SamplePosterCard(6) }
    }
}

/**
 * Draws a poster larger, as the preview a context menu lifts in the card's place.
 *
 * @param index The poster's index.
 */
@Composable
private fun PosterPreview(index: Int) {
    Box(Modifier.size(PosterPreviewSize), contentAlignment = Alignment.Center) {
        SamplePosterCard(index, Modifier.graphicsLayer { scaleX = PosterPreviewScale; scaleY = PosterPreviewScale })
    }
}

// The preview's frame and its poster's scale.
private const val PosterPreviewScale = 1.25f

private val PosterPreviewSize = DpSize(212.5.dp, 318.75.dp)

/**
 * Draws a round glass button that opens a glass menu, hiding while the menu's glass takes its place.
 *
 * @param icon The button's glyph.
 * @param name The button's name.
 * @param tuning The live settings.
 * @param modifier Modifier applied to the button.
 * @param menu The menu's entries.
 */
@Composable
private fun MenuButton(icon: ImageVector, name: String, tuning: SampleTuning, modifier: Modifier, menu: @Composable ColumnScope.() -> Unit) {
    QuvenGlassMenuBox(menu = menu, face = { GlyphFace(icon, contentDescription = null) }) {
        SampleGlassButton(
            onClick = { openMenu() },
            tuning = tuning,
            modifier = modifier.menuAnchor(),
            shown = !isMenuShown,
        ) { ink -> GlyphFace(icon, contentDescription = name, tint = ink) }
    }
}

private val SortOrders = listOf("Title", "Year", "Added")

/** The colours the system selects text in: its blue handles over a highlight of the same blue. */
private val SystemSelection = TextSelectionColors(handleColor = SystemBlue, backgroundColor = SystemBlue.copy(alpha = 0.35f))
