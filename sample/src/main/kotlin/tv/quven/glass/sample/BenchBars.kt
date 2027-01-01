package tv.quven.glass.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.quvenEvenInk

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
internal class BarPlaces(val side: Dp, val top: Dp, val apart: Dp, val title: Alignment, val titleStart: Dp, val titleTop: Dp)

internal val PhoneBar = BarPlaces(side = 20.dp, top = 68.dp, apart = 10.6.dp, title = Alignment.TopStart, titleStart = 76.dp, titleTop = 80.dp)
internal val TabletBar = BarPlaces(side = 10.dp, top = 10.dp, apart = 12.2.dp, title = Alignment.TopCenter, titleStart = 0.dp, titleTop = 22.dp)

@Composable
internal fun BoxScope.BenchBars(places: BarPlaces) {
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
