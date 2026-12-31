package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** The shape of a [QuvenGlassCircularGauge]. */
public enum class QuvenGlassGaugeStyle {
    /** An arc open at its foot, whose knob marks the value. */
    Open {
        override val valueRise: Dp get() = 1.dp

        override val holdsCaption: Boolean get() = true

        override fun DrawScope.drawRing(level: Float, color: Color) {
            val radians = Math.toRadians((OpenStart + OpenSweep * level).toDouble())
            val radius = (size.width - RingWidth.toPx()) / 2f
            val knob = Offset(center.x + radius * cos(radians).toFloat(), center.y + radius * sin(radians).toFloat())
            val gap = Path().apply { addOval(Rect(knob, RingWidth.toPx() * KnobGapShare)) }
            // The page shows through the gap about the knob.
            clipPath(gap, ClipOp.Difference) { drawArcOf(color, OpenStart, OpenSweep) }
            drawCircle(color, RingWidth.toPx() / 2f, knob)
        }
    },

    /** A whole ring, filled as far as the value. */
    Capacity {
        override val valueRise: Dp get() = 0.dp

        override val holdsCaption: Boolean get() = false

        override fun DrawScope.drawRing(level: Float, color: Color) {
            drawArcOf(color.copy(alpha = color.alpha * RingTrackShare), FromTheTop, FullTurn)
            if (level > 0f) drawArcOf(color, FromTheTop, FullTurn * level)
        }
    }, ;

    /** Gets how far above the ring's middle the value stands, making room for a caption at an open ring's foot. */
    internal abstract val valueRise: Dp

    /** Gets a value indicating whether the ring leaves room for a caption at its foot. */
    internal abstract val holdsCaption: Boolean

    /**
     * Draws the ring at [level].
     *
     * @param level The value, from 0 to 1.
     * @param color The ring's colour.
     */
    internal abstract fun DrawScope.drawRing(level: Float, color: Color)
}

private fun DrawScope.drawArcOf(color: Color, start: Float, sweep: Float) {
    val width = RingWidth.toPx()
    drawArc(color, start, sweep, false, Offset(width / 2f, width / 2f), Size(size.width - width, size.height - width), style = Stroke(width, cap = StrokeCap.Round))
}

/**
 * Draws Apple's linear gauge: a thick capsule filled as far as [value], under its name and over its value's words.
 *
 * @param value How full, from 0 to 1.
 * @param modifier Modifier applied to the gauge, which fills the width it is given.
 * @param label The gauge's name, over it, or `null` for none.
 * @param valueLabel The value's words, under it, or `null` for none.
 * @param color The colour of the filled part.
 * @param textStyle The style of the two lines, merged over the system's.
 */
@Composable
public fun QuvenGlassGauge(
    value: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    valueLabel: String? = null,
    color: Color = SliderActiveColor,
    textStyle: TextStyle = TextStyle.Default,
) {
    val words = GaugeText.merge(textStyle)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        label?.let { GlassWords(it, Modifier.padding(bottom = LabelGap), style = words) }
        QuvenGlassProgressBar(
            progress = { value },
            color = color,
            trackColor = GaugeTrack,
            height = LinearGaugeHeight,
        )
        valueLabel?.let { GlassWords(it, Modifier.padding(top = ValueGap), style = words) }
    }
}

/**
 * Draws Apple's accessory circular gauge: a ring 58 dp across holding the value's words.
 *
 * @param value How full, from 0 to 1.
 * @param valueLabel The words in the ring's middle.
 * @param modifier Modifier applied to the gauge.
 * @param style Whether the ring is open with a knob or filled from its top.
 * @param label The name in the gap of an open ring, or `null` for none.
 * @param color The colour of the value.
 * @param textStyle The style of the words, merged over the system's.
 */
@Composable
public fun QuvenGlassCircularGauge(
    value: Float,
    valueLabel: String,
    modifier: Modifier = Modifier,
    style: QuvenGlassGaugeStyle = QuvenGlassGaugeStyle.Open,
    label: String? = null,
    color: Color = Color.White,
    textStyle: TextStyle = TextStyle.Default,
) {
    val level = value.coerceIn(0f, 1f)
    Box(modifier.size(RingDiameter).progressSemantics(level), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(RingDiameter)) { with(style) { drawRing(level, color) } }
        GlassWords(
            valueLabel,
            Modifier.padding(bottom = style.valueRise * 2),
            style = GaugeValue.merge(textStyle).merge(TextStyle(color = color)),
        )
        if (style.holdsCaption && label != null) {
            GlassWords(label, style = GaugeCaption.merge(textStyle).merge(TextStyle(color = color)), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = CaptionRise))
        }
    }
}

private val RingDiameter = 58.dp
private val RingWidth = 5.5.dp
private val LinearGaugeHeight = 16.dp
private val LabelGap = 11.dp
private val ValueGap = 6.33.dp
private val CaptionRise = 3.4.dp
private const val FromTheTop = -90f
private const val FullTurn = 360f
private const val OpenStart = 135f
private const val OpenSweep = 270f
private const val KnobGapShare = 0.82f
private const val RingTrackShare = 0.35f
private val GaugeTrack = SystemFills.Track
private val GaugeText = TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp)
private val GaugeValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium)
private val GaugeCaption = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
