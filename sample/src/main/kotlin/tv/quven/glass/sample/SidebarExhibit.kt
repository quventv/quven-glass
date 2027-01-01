package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.QuvenGlassSplitView
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.rememberQuvenGlassBackdrop

/**
 * Draws a split view over the whole stage: a sidebar of glass beside the stage's content, which slides out past the start
 * edge as the content widens, and back in, as the reference's split view shows and hides its sidebar.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.AdaptiveSidebarExhibit(tuning: SampleTuning) {
    var shown by remember { mutableStateOf(true) }
    val toggle = rememberVectorPainter(SidebarSymbol)
    QuvenGlassSplitView(
        sidebarShown = shown,
        modifier = Modifier.matchParentSize().bleed(StageInset),
        ground = SampleColors.Ground,
        style = tuning.style,
        reduceMotion = tuning.reduceMotion,
        sidebar = {
            Column {
                SidebarHead(toggle) { shown = false }
                Spacer(Modifier.height(SidebarHeadGap))
                SidebarEntries.forEach { (label, icon) -> SidebarRow(label, icon) }
            }
        },
    ) {
        // The button over the detail takes the detail as its backdrop.
        val detail = rememberQuvenGlassBackdrop()
        Box(Modifier.fillMaxSize().background(SampleColors.Ground).quvenGlassSource(detail)) {
            SampleBackdropContent(Modifier.fillMaxSize().padding(top = DetailBarHeight))
        }
        if (!shown) {
            // A circle of 44, 10 dp from the detail's corner.
            QuvenGlassToolbarGroup(
                listOf(QuvenGlassToolbarItem(toggle, "Show sidebar") { shown = true }),
                modifier = Modifier.align(Alignment.TopStart).padding(PageBarMargin),
                style = tuning.style,
                backdrop = detail.takeIf { tuning.liquid },
                reduceMotion = tuning.reduceMotion,
            )
        }
    }
}

/** Draws the sidebar's title and the button that hides it. */
@Composable
private fun SidebarHead(toggle: Painter, onHide: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(SidebarHeadHeight), contentAlignment = Alignment.Center) {
        Text("Library", color = SampleColors.TextHigh, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Icon(
            toggle,
            contentDescription = "Hide sidebar",
            tint = SampleColors.TextHigh,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(24.dp)
                .clickable(interactionSource = null, indication = null, onClick = onHide),
        )
    }
}

/** Draws an entry of the sidebar. */
@Composable
private fun SidebarRow(label: String, icon: ImageVector) {
    Row(Modifier.fillMaxWidth().height(SidebarRowHeight), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(SidebarLabelStart), contentAlignment = Alignment.CenterEnd) {
            Icon(icon, contentDescription = null, tint = SampleColors.TextHigh, modifier = Modifier.padding(end = 13.dp).size(24.dp))
        }
        Text(label, color = SampleColors.TextHigh, fontSize = 17.sp)
    }
}

/** The entries of the sidebar exhibit, as the reference lists them. */
private val SidebarEntries: List<Pair<String, ImageVector>> get() = listOf(
    "Home" to Icons.Filled.Home,
    "Watch" to PlayFill,
    "Favorites" to Icons.Filled.Star,
    "Explore" to Icons.Filled.Info,
    "More" to MoreHorizontal,
)

// A sidebar list: a head of 44 over rows of 52.
private val SidebarHeadHeight = 44.dp

private val SidebarHeadGap = 10.dp
private val SidebarRowHeight = 52.dp
private val SidebarLabelStart = 67.dp

/** The height of the bar over the split view's detail, where its content starts. */
private val DetailBarHeight = 64.dp
