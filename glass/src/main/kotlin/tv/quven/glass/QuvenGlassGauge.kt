package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** The shape of a [QuvenGlassCircularGauge]. */
public enum class QuvenGlassGaugeStyle {
    /** An arc open at its foot, with a knob at the value, its name in the gap. */
    Open,

    /** A whole ring filled from its top as far as the value. */
    Capacity,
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
        label?.let { BasicText(it, Modifier.padding(bottom = LabelGap), style = words) }
        QuvenGlassProgressBar(
            progress = { value },
            color = color,
            trackColor = GaugeTrack,
            height = LinearGaugeHeight,
        )
        valueLabel?.let { BasicText(it, Modifier.padding(top = ValueGap), style = words) }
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
        Canvas(Modifier.size(RingDiameter)) {
            val width = RingWidth.toPx()
            val inset = width / 2f
            val arc = Size(size.width - width, size.height - width)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            when (style) {
                QuvenGlassGaugeStyle.Capacity -> {
                    drawArc(color.copy(alpha = color.alpha * RingTrackShare), -90f, 360f, false, Offset(inset, inset), arc, style = stroke)
                    if (level > 0f) drawArc(color, -90f, 360f * level, false, Offset(inset, inset), arc, style = stroke)
                }
                QuvenGlassGaugeStyle.Open -> {
                    drawArc(color, OpenStart, OpenSweep, false, Offset(inset, inset), arc, style = stroke)
                    val radians = Math.toRadians((OpenStart + OpenSweep * level).toDouble())
                    val radius = arc.width / 2f
                    val knob = Offset(center.x + radius * cos(radians).toFloat(), center.y + radius * sin(radians).toFloat())
                    drawCircle(Color.Black, width * KnobGapShare, knob)
                    drawCircle(color, width / 2f, knob)
                }
            }
        }
        BasicText(
            valueLabel,
            Modifier.padding(bottom = if (style == QuvenGlassGaugeStyle.Open) ValueRise * 2 else 0.dp),
            style = GaugeValue.merge(textStyle).merge(TextStyle(color = color)),
        )
        if (style == QuvenGlassGaugeStyle.Open && label != null) {
            BasicText(label, style = GaugeCaption.merge(textStyle).merge(TextStyle(color = color)), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = CaptionRise))
        }
    }
}

private val RingDiameter = 58.dp
private val RingWidth = 5.5.dp
private val LinearGaugeHeight = 16.dp
private val LabelGap = 11.dp
private val ValueGap = 6.33.dp
private val CaptionRise = 3.4.dp
private val ValueRise = 1.dp
private const val OpenStart = 135f
private const val OpenSweep = 270f
private const val KnobGapShare = 0.82f
private const val RingTrackShare = 0.35f
private val GaugeTrack = SystemFills.Track
private val GaugeText = TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp)
private val GaugeValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium)
private val GaugeCaption = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
