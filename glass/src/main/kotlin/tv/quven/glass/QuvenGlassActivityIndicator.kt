package tv.quven.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The sizes of a [QuvenGlassActivityIndicator], measured on an iPhone.
 *
 * @property diameter The indicator's width and height.
 * @property spokeLength The length of each of its eight spokes.
 * @property spokeWidth The width of a spoke, whose ends are round.
 */
public enum class QuvenGlassActivityIndicatorSize(
    public val diameter: Dp,
    public val spokeLength: Dp,
    public val spokeWidth: Dp,
) {
    /** The size of a small control, as beside a line of text. */
    Small(diameter = 14.dp, spokeLength = 4.6.dp, spokeWidth = 1.8.dp),

    /** The regular size. */
    Medium(diameter = 20.dp, spokeLength = 6.8.dp, spokeWidth = 2.5.dp),

    /** The size of a wait that fills a screen or a sheet. */
    Large(diameter = 37.dp, spokeLength = 12.7.dp, spokeWidth = 5.dp),
}

/**
 * Draws a wait as Apple's activity indicator does: eight spokes whose shade steps round, one spoke at a time.
 *
 * @param modifier Modifier applied to the indicator.
 * @param size The indicator's size.
 * @param color The colour of the spokes, at their strongest; each is drawn at its own share of it.
 * @param animating Whether the spokes turn; `false` holds them, as for a wait about to begin.
 */
@Composable
public fun QuvenGlassActivityIndicator(
    modifier: Modifier = Modifier,
    size: QuvenGlassActivityIndicatorSize = QuvenGlassActivityIndicatorSize.Medium,
    color: Color = ActivityIndicatorColor,
    animating: Boolean = true,
) {
    if (!animating) {
        SpokesCanvas(modifier.progressSemantics(), size, color, lead = { 0f })
        return
    }
    val turn = rememberInfiniteTransition(label = "activity")
    val lead by turn.animateFloat(
        initialValue = 0f,
        targetValue = SpokeCount.toFloat(),
        animationSpec = infiniteRepeatable(tween(RevolutionMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "lead",
    )
    SpokesCanvas(modifier.progressSemantics(), size, color, lead = { lead })
}

/**
 * Draws the spokes of an activity indicator, as far round as [shown] of them: the whole wheel at 1, none at 0, which a
 * pull reveals one spoke after another.
 *
 * @param size The indicator's size.
 * @param color The colour of the strongest spoke.
 * @param lead Reads which spoke leads, counted clockwise from the top; a whole number is one step.
 * @param shown The share of the spokes drawn, from 0 to 1.
 */
internal fun DrawScope.drawSpokes(size: QuvenGlassActivityIndicatorSize, color: Color, lead: Float, shown: Float = 1f) {
    val outer = size.diameter.toPx() / 2f
    val width = size.spokeWidth.toPx()
    val inner = outer - size.spokeLength.toPx() + width / 2f
    val count = (shown.coerceIn(0f, 1f) * SpokeCount).toInt()
    val step = lead.toInt().mod(SpokeCount)
    for (spoke in 0 until count) {
        // The spoke just led shows strongest, the ones behind it fade to the weakest.
        val behind = (step - spoke).mod(SpokeCount)
        val alpha = StrongestSpoke - (StrongestSpoke - WeakestSpoke) * behind / (SpokeCount - 1)
        rotate(degrees = spoke * 360f / SpokeCount) {
            drawLine(
                color = color.copy(alpha = color.alpha * alpha),
                start = Offset(center.x, center.y - inner),
                end = Offset(center.x, center.y - outer + width / 2f),
                strokeWidth = width,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun SpokesCanvas(modifier: Modifier, size: QuvenGlassActivityIndicatorSize, color: Color, lead: () -> Float) {
    Canvas(modifier.size(size.diameter)) { drawSpokes(size, color, lead()) }
}

/** The colour of the system's spokes over a dark page. */
internal val ActivityIndicatorColor: Color = Color(0xFF9D9DA5)

internal const val SpokeCount: Int = 8

private const val StrongestSpoke = 0.78f
private const val WeakestSpoke = 0.27f

// The system's wheel goes round once in about a second.
private const val RevolutionMillis = 900
