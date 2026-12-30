package tv.quven.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Draws Apple's disclosure group: a named row that opens what it holds, its chevron turning down as it does.
 *
 * @param title The group's name.
 * @param expanded Whether the group is open.
 * @param onExpandedChange Invoked with the state the row is pressed for.
 * @param modifier Modifier applied to the group.
 * @param color The colour of the name.
 * @param textStyle The style of the name, merged over the system's.
 * @param stateLabel Names the open or closed state, for accessibility, or `null` for none.
 * @param content What the group holds.
 */
@Composable
public fun QuvenGlassDisclosureGroup(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = SliderActiveColor,
    textStyle: TextStyle = TextStyle.Default,
    stateLabel: ((Boolean) -> String)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val turn by animateFloatAsState(if (expanded) 90f else 0f, tween(TurnMillis), label = "chevron")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowHeight)
                .clickable(role = Role.Button) { onExpandedChange(!expanded) }
                .semantics {
                    // The action offered is what tells a screen reader whether the group is open.
                    if (expanded) collapse { onExpandedChange(false); true } else expand { onExpandedChange(true); true }
                    stateLabel?.let { stateDescription = it(expanded) }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(title, Modifier.weight(1f), style = TextStyle(color = color, fontSize = 17.sp).merge(textStyle))
            Canvas(Modifier.padding(end = ChevronInset).offset { chevronDrift(turn / 90f) }.size(ChevronWidth, ChevronHeight).rotate(if (rtl) 180f - turn else turn)) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(0f, size.height)
                }
                drawPath(path, Color.White, style = Stroke(ChevronStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth().padding(top = ContentDrop), horizontalAlignment = Alignment.CenterHorizontally, content = content)
        }
    }
}

// As tall as the system's; a finger still finds it in the 48 dp Compose gives a smaller control.
private val RowHeight = 28.dp
private val ChevronWidth = 5.2.dp
private val ChevronHeight = 10.4.dp
private val ChevronStroke = 2.dp
private val ChevronInset = 1.67.dp
private val ContentDrop = 0.67.dp

// The system turns its chevron about a point off its middle, so an open one stands a little to the side and lower.
private fun Density.chevronDrift(turned: Float) = IntOffset((-1 * turned).dp.roundToPx(), (0.33f + 0.67f * turned).dp.roundToPx())
private const val TurnMillis = 250
