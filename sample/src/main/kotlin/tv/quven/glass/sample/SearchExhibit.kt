package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassBackdrop
import tv.quven.glass.QuvenGlassBarMinimizer
import tv.quven.glass.QuvenGlassSearchMorph
import tv.quven.glass.quvenGlassScrollEdge
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.rememberQuvenGlassBackdrop
import tv.quven.glass.rememberQuvenGlassBarMinimizer
import kotlinx.coroutines.delay

/**
 * Draws a phone's bar whose Search circle opens into a field along it, and whose folded tabs close the field, as the
 * reference's tab bar does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SearchExhibit(tuning: SampleTuning) {
    SearchBarStage(tuning, count = 3, minimizes = true, accessory = null)
}

/**
 * What a search asks of its bar: on a phone Search lights, then its circle opens into a field along the bar; on a tablet it
 * is a tab of its own, which shows its page with the field at its top, as the reference's tab bar does on an iPad.
 *
 * @param tablet Whether the bar stands on a tablet.
 */
@Stable
private class SampleSearch(private val tablet: Boolean) {

    /** Gets a value indicating whether the field stands open along the bar. */
    var isField: Boolean by mutableStateOf(false)
        private set

    /** Gets a value indicating whether Search's own page stands. */
    var isPage: Boolean by mutableStateOf(false)
        private set

    /** Gets a value indicating whether Search is lit by the press that opens it. */
    var isLit: Boolean by mutableStateOf(false)
        private set

    /** Gets a value indicating whether the bar's tabs, rather than Search, hold the choice. */
    val leavesTabsChosen: Boolean
        get() = !isField && !isPage

    /** Answers a press on Search. */
    fun press() {
        if (tablet) isPage = true else if (!isField) isLit = true
    }

    /** Closes the field. */
    fun endField() {
        isField = false
    }

    /** Leaves Search's page. */
    fun leavePage() {
        isPage = false
    }

    /** Opens the field once Search has been lit for a moment. */
    suspend fun openLit() {
        if (!isLit) return
        delay(SearchOpenDelayMillis)
        isField = true
        delay(SearchLitMillis)
        isLit = false
    }
}

/**
 * Draws a phone's bar of [count] entries with Search beside them, minimizing as the stage scrolls where it [minimizes],
 * with [accessory] above it.
 *
 * @param tuning The live settings.
 * @param count The number of entries, three or four.
 * @param minimizes Whether the bar minimizes while the stage scrolls down.
 * @param accessory Draws the accessory's content, or `null` for none.
 */
@Composable
internal fun BoxScope.SearchBarStage(tuning: SampleTuning, count: Int, minimizes: Boolean, accessory: (@Composable RowScope.() -> Unit)?) {
    val tablet = isTabletWindow()
    val search = remember(tablet) { SampleSearch(tablet) }
    LaunchedEffect(search, search.isLit) { search.openLit() }
    // The stage's scrolling minimizes the bar.
    val minimizer = rememberQuvenGlassBarMinimizer()
    val stage = LocalStageScroll.current
    DisposableEffect(stage, minimizer, minimizes) {
        if (minimizes) stage.follower = minimizer.nestedScrollConnection
        onDispose { stage.follower = null }
    }
    val page = rememberQuvenGlassBackdrop()
    CompositionLocalProvider(LocalBarLook provides systemBarLook(tablet)) {
        BoxWithConstraints(Modifier.matchParentSize().bleed(StageInset)) {
            if (search.isPage) SearchPage(Modifier.fillMaxSize().quvenGlassSource(page).quvenGlassScrollEdge(bottom = SystemBarEdge))
            val backdrop = if (search.isPage) page else LocalQuvenGlassBackdrop.current
            // A tablet stands the tabs at the start, Search at the end.
            val bar = PhoneBarLayout(count, tablet, search = true)
            SampleSearchBar(
                search,
                minimizer,
                tuning,
                bar,
                count,
                gap = if (tablet) maxWidth - PhoneBarMargin * 2 - bar.tabsWidth - PhoneBarHeight else tuning.barGap.dp,
                modifier = if (tablet) {
                    Modifier.align(Alignment.BottomStart).padding(start = PhoneBarMargin, bottom = PhoneBarBottom)
                } else {
                    Modifier.align(Alignment.BottomCenter).padding(bottom = StageInset)
                },
                backdrop = backdrop.takeIf { tuning.liquid },
                accessory = accessory,
            )
        }
    }
}

/** Draws the library's bar with Search on the sample's entries. */
@Composable
private fun SampleSearchBar(
    search: SampleSearch,
    minimizer: QuvenGlassBarMinimizer,
    tuning: SampleTuning,
    bar: PhoneBarLayout,
    count: Int,
    gap: Dp,
    modifier: Modifier,
    backdrop: QuvenGlassBackdrop?,
    accessory: (@Composable RowScope.() -> Unit)?,
) {
    var held by remember { mutableIntStateOf(0) }
    val hold: (Int) -> Unit = { index ->
        held = index
        search.leavePage()
    }
    QuvenGlassSearchMorph(
        searching = search.isField,
        onSearch = search::press,
        onEndSearch = search::endField,
        minimized = minimizer.minimized,
        onExpand = minimizer::expand,
        tabsWidth = bar.tabsWidth,
        height = PhoneBarHeight,
        gap = gap,
        heldCentre = bar.glyphCentre(held),
        modifier = modifier,
        style = tuning.style,
        backdrop = backdrop,
        reduceMotion = tuning.reduceMotion,
        tabs = { SampleTabs(if (search.isPage) -1 else held, hold, tuning, count, bar.entrySize) },
        tabsFace = { SampleTabsFace(count, held, selected = search.leavesTabsChosen, tuning) },
        heldGlyph = { SampleHeldGlyph(held, selected = search.leavesTabsChosen) },
        searchGlyph = { SampleSearchGlyph(selected = search.isLit || search.isPage) },
        field = { SampleSearchField(focused = search.isField) },
        accessory = accessory,
    )
}

/** Draws the field a search is typed in, which takes the keyboard once it is [focused], as the reference's does. */
@Composable
private fun SampleSearchField(focused: Boolean) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focused) { if (focused) focus.requestFocus() }
    BasicTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier.focusRequester(focus),
        singleLine = true,
        textStyle = TextStyle(color = SampleColors.TextHigh, fontSize = 17.sp),
        cursorBrush = SolidColor(SystemBlue),
        decorationBox = { inner ->
            if (text.isEmpty()) Text("Search", color = SampleColors.TextMedium, fontSize = 17.sp)
            inner()
        },
    )
}

/**
 * Draws the page a tablet's Search tab shows, as the reference's tab bar shows it on an iPad: a large title over a field,
 * the stage's content under them.
 *
 * @param modifier Modifier applied to the page.
 */
@Composable
private fun SearchPage(modifier: Modifier) {
    Box(modifier.background(SampleColors.Ground)) {
        SampleBackdropContent(Modifier.fillMaxSize(), top = SearchPageContentTop)
        Text(
            "Search",
            color = SampleColors.TextHigh,
            fontSize = 34.sp,
            lineHeight = 41.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = SearchPageTitleTop),
        )
        Row(
            Modifier
                .padding(start = SearchFieldInset, end = SearchFieldInset, top = SearchFieldTop)
                .fillMaxWidth()
                .height(SearchFieldHeight)
                .background(SearchFieldColour, CircleShape)
                .padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = SampleColors.TextMedium, modifier = Modifier.size(20.dp))
            Text("Search", color = SampleColors.TextMedium, fontSize = 17.sp)
        }
    }
}

// The places of a search page's title, field and content.
private val SearchPageTitleTop = 68.dp

private val SearchFieldTop = 117.dp
private val SearchFieldHeight = 44.dp
private val SearchFieldInset = 8.dp
private val SearchPageContentTop = 175.6.dp
private val SearchFieldColour = Color(0xFF242325)

/** How long Search stands chosen before the bar opens into the field, as the reference's tab bar waits. */
private const val SearchOpenDelayMillis = 215L

/** How long Search stays lit as chosen once the field opens, before its glyph fades back to the field's colour. */
private const val SearchLitMillis = 50L
