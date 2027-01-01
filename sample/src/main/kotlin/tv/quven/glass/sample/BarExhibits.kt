package tv.quven.glass.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassContainer
import tv.quven.glass.QuvenGlassMinimizingBar
import tv.quven.glass.QuvenGlassScrollEdgeStyle
import tv.quven.glass.QuvenGlassSegmentedTrack
import tv.quven.glass.QuvenGlassToolbarGap
import tv.quven.glass.QuvenGlassToolbarGroup
import tv.quven.glass.QuvenGlassToolbarItem
import tv.quven.glass.QuvenGlassToolbarJoin
import tv.quven.glass.QuvenGlassTrackFeel
import tv.quven.glass.quvenGlassScrollEdge
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.rememberQuvenGlassAppearance
import tv.quven.glass.rememberQuvenGlassBackdrop
import tv.quven.glass.rememberQuvenGlassBarMinimizer

/**
 * Draws a phone's bar of four entries and Search at rest, as the reference's system tab bar stands: it neither minimizes
 * nor gives way to an accessory.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.TabBarExhibit(tuning: SampleTuning) {
    SearchBarStage(tuning, count = 4, minimizes = false, accessory = null)
}

/**
 * Draws a phone's bar of four entries that minimizes while the stage scrolls down, and grows back when the stage returns
 * to its top or the minimized bar is pressed, as the reference's tab bar does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.MinimizingTabBarExhibit(tuning: SampleTuning) {
    MinimizingBarStage(tuning)
}

/**
 * Draws the bar with Search beside its tabs and a player's strip above it, which comes down between the folded tabs and
 * Search while the bar is minimized, as the reference's bottom accessory does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.BottomAccessoryExhibit(tuning: SampleTuning) {
    SearchBarStage(tuning, count = 3, minimizes = true) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(rememberVectorPainter(MusicNote), contentDescription = null, tint = SampleColors.TextHigh, modifier = Modifier.size(20.dp))
            Text("Now playing", color = SampleColors.TextHigh, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(PlayFill, contentDescription = "Play", tint = SampleColors.TextHigh, modifier = Modifier.size(22.dp))
            Icon(rememberVectorPainter(FastForward), contentDescription = "Next", tint = SampleColors.TextHigh, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Draws a phone's bar of four entries that minimizes as the stage scrolls.
 *
 * @param tuning The live settings.
 */
@Composable
private fun BoxScope.MinimizingBarStage(tuning: SampleTuning) {
    var held by remember { mutableIntStateOf(0) }
    val minimizer = rememberQuvenGlassBarMinimizer()
    val stage = LocalStageScroll.current
    DisposableEffect(stage, minimizer) {
        stage.follower = minimizer.nestedScrollConnection
        onDispose { stage.follower = null }
    }
    // On a tablet the bar is as wide as its entries.
    val tablet = isTabletWindow()
    val bar = PhoneBarLayout(count = 4, tablet, search = false)
    CompositionLocalProvider(LocalBarLook provides systemBarLook(tablet)) {
        Box(Modifier.matchParentSize().bleed(StageInset)) {
            QuvenGlassMinimizingBar(
                minimized = minimizer.minimized,
                onExpand = minimizer::expand,
                leaning = minimizer::leaning,
                tabsWidth = bar.tabsWidth,
                height = PhoneBarHeight,
                heldCentre = bar.glyphCentre(held),
                modifier = if (tablet) {
                    Modifier.align(Alignment.BottomCenter).padding(start = PhoneBarMargin, end = PhoneBarMargin, bottom = PhoneBarBottom).fillMaxWidth()
                } else {
                    Modifier.align(Alignment.BottomCenter).padding(bottom = StageInset).wrapContentWidth(unbounded = true)
                },
                style = tuning.style,
                reduceMotion = tuning.reduceMotion,
                tabs = { SampleTabs(held, onHold = { held = it }, tuning = tuning, count = bar.count, entrySize = bar.entrySize) },
                tabsFace = { SampleTabsFace(count = bar.count, held = held, selected = true, tuning = tuning) },
                heldGlyph = { SampleHeldGlyph(held, selected = true) },
            )
        }
    }
}

/** Relays the scrolling of the stage's content to the exhibit that follows it, if any. */
internal class StageScroll : NestedScrollConnection {

    /** Gets or sets the connection the scrolling is handed to. */
    var follower: NestedScrollConnection? = null

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        follower?.onPostScroll(consumed, available, source) ?: Offset.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        follower?.onPostFling(consumed, available) ?: Velocity.Zero
}

/** Provides the stage's scrolling to its exhibit. */
internal val LocalStageScroll: ProvidableCompositionLocal<StageScroll> = staticCompositionLocalOf { StageScroll() }

/**
 * Draws a page of its own whose content scrolls under a bar at its top and a toolbar at its bottom, softly or with a hard
 * edge as the bar's control chooses, as the reference's page does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.ScrollEdgeExhibit(tuning: SampleTuning) {
    var hard by remember { mutableStateOf(false) }
    PageStage(
        tuning,
        edge = if (hard) QuvenGlassScrollEdgeStyle.Hard else QuvenGlassScrollEdgeStyle.Soft,
        top = { EdgeStyleTrack(hard, onHard = { hard = it }, tuning = tuning) },
        bottom = { PlaybackToolbarItems(tuning) },
    )
}

/**
 * Draws a page with a toolbar along its top, a back button, a title, a group of two buttons and one more, and a toolbar
 * along its bottom, as the reference's navigation bar and toolbar group their items.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.ToolbarExhibit(tuning: SampleTuning) {
    val share = rememberVectorPainter(ShareUp)
    val heart = rememberVectorPainter(Icons.Outlined.FavoriteBorder)
    val more = rememberVectorPainter(MoreHorizontal)
    val back = rememberVectorPainter(ChevronBack)
    PageStage(
        tuning,
        edge = QuvenGlassScrollEdgeStyle.Soft,
        top = {
            // The title is centred in the bar, between its groups.
            QuvenGlassContainer(Modifier.fillMaxWidth().padding(horizontal = PageBarMargin), style = tuning.style, spacing = QuvenGlassToolbarJoin) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QuvenGlassToolbarGroup(
                        listOf(QuvenGlassToolbarItem(back, "Back") {}),
                        modifier = Modifier.align(Alignment.CenterStart),
                        style = tuning.style,
                        reduceMotion = tuning.reduceMotion,
                    )
                    Text("Library", color = SampleColors.TextHigh, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                        QuvenGlassToolbarGroup(
                            listOf(QuvenGlassToolbarItem(share, "Share") {}, QuvenGlassToolbarItem(heart, "Favorite") {}),
                            style = tuning.style,
                            reduceMotion = tuning.reduceMotion,
                        )
                        Spacer(Modifier.width(QuvenGlassToolbarGap))
                        QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(more, "More") {}), style = tuning.style, reduceMotion = tuning.reduceMotion)
                    }
                }
            }
        },
        bottom = { PlaybackToolbarItems(tuning) },
    )
}

/**
 * Draws the bottom toolbar's items of a page: Shuffle at its start and Play at its end, each a toolbar group of its own,
 * as the reference's toolbar parts them with a spacer.
 *
 * @param tuning The live settings.
 */
@Composable
private fun PlaybackToolbarItems(tuning: SampleTuning) {
    QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(rememberVectorPainter(Shuffle), "Shuffle") {}), style = tuning.style, reduceMotion = tuning.reduceMotion)
    QuvenGlassToolbarGroup(listOf(QuvenGlassToolbarItem(rememberVectorPainter(PlayFill), "Play") {}), style = tuning.style, reduceMotion = tuning.reduceMotion)
}

/**
 * Draws a page of its own over the whole stage: content that scrolls under a bar at its top and a toolbar at its
 * bottom, meeting them with [edge], and the glass of both bars standing over that content.
 *
 * @param tuning The live settings.
 * @param edge How the content meets the bars.
 * @param top Draws the top bar's content, centred in it.
 * @param bottom Draws the bottom toolbar's items, spread along it.
 */
@Composable
private fun BoxScope.PageStage(
    tuning: SampleTuning,
    edge: QuvenGlassScrollEdgeStyle,
    top: @Composable () -> Unit,
    bottom: @Composable RowScope.() -> Unit,
) {
    val page = rememberQuvenGlassBackdrop()
    Box(Modifier.matchParentSize().bleed(StageInset)) {
        StageBackdropContent(
            Modifier.fillMaxSize().quvenGlassSource(page).quvenGlassScrollEdge(top = PageBarHeight, bottom = PageBarHeight, style = edge),
            top = PageBarHeight,
        )
        CompositionLocalProvider(LocalQuvenGlassBackdrop provides page.takeIf { tuning.liquid }) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(PageBarHeight), contentAlignment = Alignment.Center) { top() }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(PageBarHeight).padding(horizontal = PageBarMargin),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                content = bottom,
            )
        }
    }
}

/**
 * Draws the control choosing a soft or a hard edge.
 *
 * @param hard Whether the hard edge is chosen.
 * @param onHard Invoked with whether the hard edge was pressed.
 * @param tuning The live settings.
 */
@Composable
private fun EdgeStyleTrack(hard: Boolean, onHard: (Boolean) -> Unit, tuning: SampleTuning) {
    val options = listOf(false, true)
    val appearance = rememberQuvenGlassAppearance()
    QuvenGlassSegmentedTrack(
        options = options,
        held = if (hard) 1 else 0,
        optionSize = DpSize(88.dp, 32.dp),
        style = tuning.style,
        gap = 2.dp,
        inset = 4.dp,
        reduceMotion = tuning.reduceMotion,
        feel = QuvenGlassTrackFeel.Selector,
        onDraggedTo = onHard,
        appearance = appearance,
    ) { option, _ ->
        Box(
            Modifier.fillMaxSize().selectable(selected = option == hard, role = Role.RadioButton, interactionSource = null, indication = null) { onHard(option) },
            contentAlignment = Alignment.Center,
        ) {
            Text(if (option) "Hard" else "Soft", color = appearance.contentColor(SampleColors.TextHigh, SampleColors.TextHighOnLight), fontSize = 15.sp)
        }
    }
}

/**
 * Lays the content out [by] beyond each edge of the room it is given, so it covers the stage's inset too.
 *
 * @param by How far the content reaches past each edge.
 * @return The modifier.
 */
internal fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val reach = by.roundToPx() * 2
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + reach, maxWidth = constraints.maxWidth + reach, minHeight = constraints.maxHeight + reach, maxHeight = constraints.maxHeight + reach))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-reach / 2, -reach / 2) }
}

/** The height of the bars over the scroll edge page's edges, as the reference's navigation bar and toolbar stand. */
private val PageBarHeight = 64.dp
