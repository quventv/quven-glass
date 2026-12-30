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
import kotlin.math.floor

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
    Small(diameter = 14.dp, spokeLength = 4.dp, spokeWidth = 2.dp),

    /** The regular size. */
    Medium(diameter = 20.dp, spokeLength = 6.65.dp, spokeWidth = 2.5.dp),

    /** The size of a wait that fills a screen or a sheet. */
    Large(diameter = 35.dp, spokeLength = 12.7.dp, spokeWidth = 5.dp),
}

/**
 * Draws a wait as Apple's activity indicator does: eight spokes whose shade steps round, half a spoke at a time.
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
 * Draws the eight spokes of a wait.
 *
 * @param size The indicator's size.
 * @param color The colour of a spoke at full strength.
 * @param light Returns how strongly a spoke shows, counted clockwise from the top; one of no strength is left out.
 */
internal fun DrawScope.drawSpokes(size: QuvenGlassActivityIndicatorSize, color: Color, light: (spoke: Int) -> Float) {
    val outer = size.diameter.toPx() / 2f
    val width = size.spokeWidth.toPx()
    val inner = outer - size.spokeLength.toPx() + width / 2f
    for (spoke in 0 until SpokeCount) {
        val strength = light(spoke)
        if (strength <= 0f) continue
        rotate(degrees = spoke * 360f / SpokeCount) {
            drawLine(
                color = color.copy(alpha = color.alpha * strength),
                start = Offset(center.x, center.y - inner),
                end = Offset(center.x, center.y - outer + width / 2f),
                strokeWidth = width,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Returns how strongly a spoke shows: the leading one strongest, the ones behind it fading to the weakest within half the wheel. The wheel
 * steps by half a spoke.
 *
 * @param lead Which spoke leads, counted clockwise from the top.
 * @param spoke The spoke, counted likewise.
 * @return Its share of the wait's colour.
 */
internal fun spokeLight(lead: Float, spoke: Int): Float {
    val behind = (floor(lead * StepsPerSpoke) / StepsPerSpoke - spoke).mod(SpokeCount.toFloat())
    return WeakestSpoke + (StrongestSpoke - WeakestSpoke) * (1f - behind / FadingSpokes).coerceAtLeast(0f)
}

@Composable
private fun SpokesCanvas(modifier: Modifier, size: QuvenGlassActivityIndicatorSize, color: Color, lead: () -> Float) {
    Canvas(modifier.size(size.diameter)) { drawSpokes(size, color) { spokeLight(lead(), it) } }
}

/** The colour of the system's spokes over a dark page. */
internal val ActivityIndicatorColor: Color = Color(0xFF9D9DA5)

internal const val SpokeCount: Int = 8

internal const val StrongestSpoke = 0.764f
private const val WeakestSpoke = 0.242f

// How many spokes behind the leading one still fade; the rest stand at the weakest.
private const val FadingSpokes = 4f
private const val StepsPerSpoke = 2f

// Sixteen steps of three frames at 60 a second.
private const val RevolutionMillis = 800
