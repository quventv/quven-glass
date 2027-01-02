package tv.quven.glass.sample

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassContainer
import tv.quven.glass.QuvenGlassMinimizingBar
import tv.quven.glass.QuvenGlassScrollEdgeStyle
import tv.quven.glass.QuvenGlassSidebarForm
import tv.quven.glass.QuvenGlassSplitView
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.QuvenGlassToolbarPlace
import tv.quven.glass.quvenEvenInk
import tv.quven.glass.quvenGlassInk
import tv.quven.glass.quvenGlassScrollEdge
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.quvenLiquidGlass
import tv.quven.glass.rememberQuvenGlassBackdrop
import tv.quven.glass.rememberQuvenGlassBarMinimizer

/** The picture the bench shows, for a scene that scrolls it. */
internal val LocalBenchPicture = staticCompositionLocalOf<ImageBitmap?> { null }

/** Draws discs and capsules of glass close enough to flow together, each pair in a container of its own. */
@Composable
internal fun BenchJoins() {
    val pair: @Composable (Int, Int, Int) -> Unit = { gap, x, y ->
        QuvenGlassContainer(Modifier.at(x, y), spacing = JoinSpacing) { Row(horizontalArrangement = Arrangement.spacedBy(gap.dp)) { repeat(2) { Piece(70.dp, 70.dp) } } }
    }
    pair(2, 24, 90)
    pair(10, 230, 90)
    pair(-14, 24, 200)
    pair(16, 230, 200)
    QuvenGlassContainer(Modifier.at(24, 320), spacing = JoinSpacing) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Piece(200.dp, 54.dp)
            Piece(54.dp, 54.dp)
        }
    }
    QuvenGlassContainer(Modifier.at(310, 310), spacing = JoinSpacing) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Piece(90.dp, 90.dp)
            Piece(44.dp, 44.dp)
        }
    }
}

@Composable
private fun Piece(width: Dp, height: Dp) = Box(Modifier.size(width, height).quvenLiquidGlass(LocalQuvenGlassBackdrop.current, shape = CircleShape))

/**
 * Where a page of the bench stands under its bars.
 *
 * @property rise How far the page has scrolled under the bar at the top.
 * @property topBar The room the bar at the top takes, from the window's edge.
 * @property footBar The room the toolbar takes at the foot.
 * @property titleTop The room above the title.
 * @property footSide The room between the buttons at the foot and the window's sides.
 * @property footGap The room under them.
 * @property foot How large they are, which an iPad draws as those of its bar at the top.
 */
internal class PagePlaces(val rise: Dp, val topBar: Dp, val footBar: Dp, val titleTop: Dp, val footSide: Dp, val footGap: Dp, val foot: QuvenGlassToolbarPlace) {

    companion object {
        /** Gets the places an iPhone gives them. */
        val Phone: PagePlaces = PagePlaces(rise = 78.dp, topBar = 122.dp, footBar = 86.dp, titleTop = 80.dp, footSide = 28.dp, footGap = 28.dp, foot = QuvenGlassToolbarPlace.Foot)

        /** Gets the places an iPad gives them, its page in the middle of the window. */
        val Tablet: PagePlaces = PagePlaces(rise = 136.2.dp, topBar = 64.dp, footBar = 77.dp, titleTop = 22.dp, footSide = 10.dp, footGap = 26.dp, foot = QuvenGlassToolbarPlace.Top)
    }
}

/** Draws a page whose content meets a navigation bar and a toolbar with [style], where [places] stands them. */
@Composable
internal fun BoxScope.BenchEdges(style: QuvenGlassScrollEdgeStyle, places: PagePlaces = PagePlaces.Phone) {
    val page = rememberQuvenGlassBackdrop()
    BenchScrollingPage(places.rise, Modifier.quvenGlassSource(page).quvenGlassScrollEdge(top = places.topBar, bottom = places.footBar, style = style))
    CompositionLocalProvider(LocalQuvenGlassBackdrop provides page) {
        BasicText("Library", Modifier.align(Alignment.TopCenter).padding(top = places.titleTop), style = BenchText.copy(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold).quvenEvenInk())
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = places.footSide, end = places.footSide, bottom = places.footGap), Arrangement.SpaceBetween) {
            BenchFootGroup("share", place = places.foot)
            BenchFootGroup("play", place = places.foot)
        }
    }
}

/** Draws the toolbar at the foot of a page, with groups of three, of two and of one. */
@Composable
internal fun BoxScope.BenchFootGroups() {
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 28.dp, vertical = 28.dp), Arrangement.spacedBy(10.6.dp)) {
        BenchFootGroup("share", "heart", "more")
        Spacer(Modifier.weight(1f))
        BenchFootGroup("heart", "play")
        BenchFootGroup("more")
    }
}

@Composable
private fun BenchFootGroup(vararg glyphs: String, place: QuvenGlassToolbarPlace = QuvenGlassToolbarPlace.Foot) =
    QuvenGlassToolbarGroup(glyphs.map { QuvenGlassToolbarItem(barGlyph(it), it) {} }, place = place)

/** Draws the tab bar over a page that scrolls, which folds it, with a player's strip above it. */
@Composable
internal fun BoxScope.BenchFolding() {
    var held by remember { mutableIntStateOf(0) }
    val minimizer = rememberQuvenGlassBarMinimizer()
    val page = rememberQuvenGlassBackdrop()
    BenchScrollingPage(0.dp, Modifier.nestedScroll(minimizer.nestedScrollConnection).quvenGlassSource(page))
    CompositionLocalProvider(LocalQuvenGlassBackdrop provides page) {
        QuvenGlassMinimizingBar(
            minimized = minimizer.minimized,
            onExpand = minimizer::expand,
            leaning = minimizer::leaning,
            tabsWidth = BenchTabs.Width,
            height = BenchTabs.Height,
            heldCentre = BenchTabs.glyphCentre(held),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 21.dp).width(BenchTabs.Width),
            tabs = { BenchTabTrack(held, { held = it }) },
            tabsFace = { BenchTabFaces(held) },
            heldGlyph = { BenchTabGlyph(BenchTabs.Entries[held], SystemBlue, Modifier.align(Alignment.Center).quvenGlassInk()) },
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                BenchGlyph("heart", 20.dp, Color.White)
                BasicText("Now playing", Modifier.weight(1f), style = BenchText.copy(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold).quvenEvenInk())
                BenchGlyph("play", 22.dp, Color.White)
            }
        }
    }
}

/** Draws the sidebar beside a page of the picture, for a canvas as wide as an iPad's. */
@Composable
internal fun BoxScope.BenchSidebar() {
    QuvenGlassSplitView(sidebarShown = true, modifier = Modifier.matchParentSize(), form = QuvenGlassSidebarForm.Docked, sidebar = {}) {
        // Twice across, as an iPad is wider than the picture.
        Row(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)) { repeat(2) { BenchPicture() } }
    }
}

/** Draws the bench's picture as a page that scrolls, from [from] on, once the finger has gone as far as on an iPhone. */
@Composable
private fun BoxScope.BenchScrollingPage(from: Dp, modifier: Modifier) {
    val density = LocalDensity.current
    val device = LocalViewConfiguration.current
    val start = with(density) { from.roundToPx() }
    CompositionLocalProvider(LocalViewConfiguration provides remember(device, density) { LateScroll(device, with(density) { PageSlop.toPx() }) }) {
        Box(Modifier.matchParentSize().background(Color.Black).then(modifier).verticalScroll(rememberScrollState(start)), Alignment.TopCenter) {
            BenchPicture()
        }
    }
}

/**
 * The gestures of a device whose pages set off later.
 *
 * @param device The device's own gestures.
 * @property touchSlop How far a finger goes before a page follows it, in pixels.
 */
private class LateScroll(device: ViewConfiguration, override val touchSlop: Float) : ViewConfiguration by device

// As large as the iPhone shows it, whatever the canvas's density.
@Composable
private fun BenchPicture() {
    val picture = LocalBenchPicture.current ?: return
    Image(picture, contentDescription = null, Modifier.size(DpSize(picture.width.pt, picture.height.pt)), contentScale = ContentScale.FillBounds)
}

/** The number of pixels of the bench's pictures in a point of an iPhone's screen. */
internal const val PicturePixels = 3f

private val Int.pt: Dp get() = (this / PicturePixels).dp
private val JoinSpacing = 24.dp
private val PageSlop = 8.7.dp
