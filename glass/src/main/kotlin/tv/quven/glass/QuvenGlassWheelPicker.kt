package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Draws Apple's wheel picker: the options on a cylinder, the one in the band chosen, the others turned away and fading;
 * a drag turns the wheel, a fling lets it run to rest on an option and a press on a row brings it to the band.
 *
 * @param T The type of the options.
 * @param options The options, in order.
 * @param selected The chosen option.
 * @param onSelect Invoked with the option the wheel comes to rest on.
 * @param modifier Modifier applied to the picker, which fills the width it is given.
 * @param label Names an option.
 * @param textStyle The style of the names, merged over the system's.
 * @throws IllegalArgumentException [options] is empty.
 */
@Composable
public fun <T> QuvenGlassWheelPicker(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    textStyle: TextStyle = TextStyle.Default,
) {
    require(options.isNotEmpty()) { "A wheel needs at least one option." }
    val chosen = options.indexOf(selected).coerceAtLeast(0)
    val state = rememberLazyListState(chosen)
    val select by rememberUpdatedState(onSelect)
    val values by rememberUpdatedState(options)
    val held by rememberUpdatedState(selected)
    LaunchedEffect(state) { state.onTurned { row -> values.getOrNull(row)?.takeIf { it != held }?.let(select) } }
    LaunchedEffect(chosen) {
        if (!state.isScrollInProgress && state.centredOption() != chosen) state.scrollToItem(chosen)
    }
    val words = TextStyle(color = Color.White, fontSize = 23.sp).merge(textStyle)
    Box(modifier.fillMaxWidth().height(PickerHeight), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(BandHeight).background(BandColor, CircleShape))
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(state)),
            modifier = Modifier.fillMaxWidth().height(PickerHeight).semantics { collectionInfo = CollectionInfo(options.size, 1) },
            contentPadding = PaddingValues(vertical = (PickerHeight - RowHeight) / 2),
        ) {
            items(options.size) { index -> WheelRow(state, index, chosen = index == chosen) { BasicText(label(options[index]), style = words, maxLines = 1) } }
        }
    }
}

/** Calls [choose] with the row a turn of the wheel ends on. Only a turn is a choice: a wheel at rest says nothing, whatever it was handed. */
private suspend fun LazyListState.onTurned(choose: (row: Int) -> Unit) = snapshotFlow { isScrollInProgress }
    .distinctUntilChanged()
    .drop(1)
    .filter { scrolling -> !scrolling }
    .collect { choose(centredOption()) }

/** Draws a row of the wheel where its cylinder has turned it; a press brings it to the middle. */
@Composable
private fun WheelRow(state: LazyListState, index: Int, chosen: Boolean, words: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .graphicsLayer { turnOnWheel(state, index) }
            .clickable(interactionSource = null, indication = null, role = Role.RadioButton) { scope.launch { state.animateScrollToItem(index) } }
            .semantics { selected = chosen },
        contentAlignment = Alignment.Center,
    ) { words() }
}

// Lays a row on the cylinder: its offset from the middle turns it, squashes it and fades it.
private fun GraphicsLayerScope.turnOnWheel(state: LazyListState, index: Int) {
    val info = state.layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index }
    val flat = if (item == null) Float.POSITIVE_INFINITY else item.offset + item.size / 2f - (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val angle = wheelAngle(flat, RowHeight.toPx())
    if (item == null || abs(angle) >= PI / 2) {
        alpha = 0f
        return
    }
    translationY = (CylinderRadius.toPx() * sin(angle) - flat).toFloat()
    scaleY = cos(angle).toFloat()
    alpha = wheelFade(angle)
}

// The option nearest the middle of the list, or -1 while none is laid out.
private fun LazyListState.centredOption(): Int {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - middle) }?.index ?: -1
}

/**
 * Returns how far a row [offset] pixels from the middle of a flat list is turned on the cylinder, in radians.
 *
 * @param offset The distance from the middle, in pixels.
 * @param row The height of a row, in pixels.
 * @return The angle.
 */
internal fun wheelAngle(offset: Float, row: Float): Double = (offset / row) * RowAngle

/**
 * Returns the opacity of a row turned by [angle]: whole in the band, fading away towards the top and the foot.
 *
 * @param angle The turn, in radians.
 * @return The opacity, from 0 to 1.
 */
internal fun wheelFade(angle: Double): Float {
    val turn = (abs(angle) / RowAngle).toFloat()
    return when {
        turn <= 0.5f -> 1f
        turn < 1f -> 1f - (turn - 0.5f) * 2f * (1f - NearShade)
        else -> (NearShade - (turn - 1f) * FarFade).coerceAtLeast(0f)
    }
}

/** How far apart two rows stand round the cylinder, as measured on an iPhone: 20.7 degrees. */
private val RowAngle: Double = Math.toRadians(20.7)

private val RowHeight = 32.dp
private val BandHeight = 32.dp
private val PickerHeight = 216.dp
private val CylinderRadius = 85.dp
private val BandColor = Color(0xFF161618)
private const val NearShade = 0.34f
private const val FarFade = 0.08f
