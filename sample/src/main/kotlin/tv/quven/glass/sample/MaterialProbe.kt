package tv.quven.glass.sample

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.quven.glass.QuvenGlassStyle
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.quvenLiquidGlass
import tv.quven.glass.rememberQuvenGlassBackdrop

/** The colours of the rows, as the iOS reference's material probe stacks them on a phone. */
private val ProbeColours = listOf(
    Color(0xFFFFFFFF), Color(0xFF808080), Color(0xFF000000),
    Color(0xFFFF1744), Color(0xFF00E676), Color(0xFF2979FF), Color(0xFFFFEA00),
)

/** The height of a colour's row. */
private val ProbeRow = 128.dp

/** The room before the first circle of a row. */
private val ProbeStart = 16.dp

/** The room between two circles of a row. */
private val ProbeGap = 12.dp

/** The circles of the edge probe: each size and the height of its centre, as the iOS reference's edge probe lays them. */
private val EdgeCircles = listOf(40 to 64, 56 to 192, 90 to 320, 112 to 448, 200 to 632, 300 to 840)

/** The place the edge of the edge probe runs at, from the left. */
private val EdgeAt = 200.dp

/**
 * Draws glass circles of several sizes astride an edge of white and black, so the blur under each is read from how the
 * edge spreads across it.
 */
@Composable
internal fun EdgeProbe() {
    val backdrop = rememberQuvenGlassBackdrop()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize().quvenGlassSource(backdrop)) { drawRect(Color.White, size = Size(EdgeAt.toPx(), size.height)) }
        EdgeCircles.forEach { (diameter, centre) ->
            Box(
                Modifier
                    .offset(EdgeAt - (diameter / 2).dp, (centre - diameter / 2).dp)
                    .size(diameter.dp)
                    .quvenLiquidGlass(backdrop, QuvenGlassStyle.Standard, CircleShape),
            )
        }
    }
}

/**
 * Draws glass circles of [sizes] over rows of flat colour, at the places where the iOS reference's material probe draws
 * them on a phone, so the tone each size gives every colour is read at the same points of both captures.
 *
 * @param sizes The diameters of the circles of a row.
 */
@Composable
internal fun MaterialProbe(sizes: List<Dp>) {
    val backdrop = rememberQuvenGlassBackdrop()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize().quvenGlassSource(backdrop)) {
            val row = ProbeRow.toPx()
            ProbeColours.forEachIndexed { index, colour -> drawRect(colour, Offset(0f, index * row), Size(size.width, row)) }
        }
        ProbeColours.indices.forEach { index ->
            var x = ProbeStart
            sizes.forEach { diameter ->
                Box(
                    Modifier
                        .offset(x, ProbeRow * index + (ProbeRow - diameter) / 2)
                        .size(diameter)
                        .quvenLiquidGlass(backdrop, QuvenGlassStyle.Standard, CircleShape),
                )
                x += diameter + ProbeGap
            }
        }
    }
}
