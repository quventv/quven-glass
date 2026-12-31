package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Draws Apple's stepper: a capsule of two presses, one taking a step down and one up, parted by a hairline.
 *
 * @param onDecrement Invoked for a step down.
 * @param onIncrement Invoked for a step up.
 * @param decrementLabel The name of the step down, for accessibility.
 * @param incrementLabel The name of the step up, for accessibility.
 * @param modifier Modifier applied to the stepper.
 * @param canDecrement Whether a step down can be taken; `false` dims the press.
 * @param canIncrement Whether a step up can be taken.
 * @param containerColor The colour of the capsule.
 * @param color The colour of the two signs.
 */
@Composable
public fun QuvenGlassStepper(
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decrementLabel: String,
    incrementLabel: String,
    modifier: Modifier = Modifier,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    containerColor: Color = StepperContainer,
    color: Color = Color.White,
) {
    Row(modifier.size(StepperWidth, StepperHeight).clip(CircleShape), verticalAlignment = Alignment.CenterVertically) {
        StepPress(onDecrement, decrementLabel, canDecrement, containerColor, color, plus = false, Modifier.weight(1f))
        Box(Modifier.width(1.dp).fillMaxHeight().background(containerColor), contentAlignment = Alignment.Center) {
            Box(Modifier.size(1.dp, DividerHeight).background(StepperDivider))
        }
        StepPress(onIncrement, incrementLabel, canIncrement, containerColor, color, plus = true, Modifier.weight(1f))
    }
}

// Half of the capsule. Held, its fill turns black for as much as it was light, at once and back, as read on an iPhone with iOS 27.
@Composable
private fun StepPress(onClick: () -> Unit, label: String, enabled: Boolean, fill: Color, color: Color, plus: Boolean, modifier: Modifier) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    Box(
        modifier
            .fillMaxHeight()
            .background(if (pressed) Color.Black.copy(alpha = fill.alpha) else fill)
            .clickable(interactionSource = presses, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(SignSize)) {
            val ink = if (enabled) color else color.copy(alpha = color.alpha * DisabledShare)
            val stroke = SignWidth.toPx()
            val half = size.width / 2f
            drawLine(ink, Offset(0f, center.y), Offset(size.width, center.y), stroke, StrokeCap.Round)
            if (plus) drawLine(ink, Offset(center.x, center.y - half), Offset(center.x, center.y + half), stroke, StrokeCap.Round)
        }
    }
}

private val StepperWidth = 93.dp
private val StepperHeight = 32.dp
private val DividerHeight = 23.dp
private val SignSize = 10.5.dp
private val SignWidth = 2.dp
private const val DisabledShare = 0.3f
private val StepperContainer = SystemFills.Faint
private val StepperDivider = SystemFills.Quiet
