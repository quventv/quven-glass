package tv.quven.glass

import android.graphics.ComposeShader
import android.graphics.PorterDuff
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.floor

/**
 * Draws words of the library's own as heavy as the system draws them on an iPhone.
 *
 * @param text The words.
 * @param modifier Modifier applied to the words.
 * @param style Their style, its colour among it.
 * @param maxLines The most lines they run to.
 * @param overflow What becomes of the words past them.
 */
@Composable
internal fun GlassWords(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) = BasicText(text, modifier, style.quvenEvenInk(), maxLines = maxLines, overflow = overflow)

/**
 * Draws a word with its middle at the very middle of the room it is given, or at another share of it, between two pixels where that is where it
 * falls, as the system sets the days of a calendar, their names and the value in a ring: the word is drawn on whole pixels, and that picture of it
 * laid where it belongs. Its middle is that of its exact width rounded up, where a layout sums widths rounded letter by letter and keeps to whole
 * pixels.
 *
 * @param text The word, on one line.
 * @param style Its style.
 * @param at Where its middle stands, as a share of the room's width from its start.
 */
@Composable
internal fun CentredWords(text: String, style: TextStyle, at: Float = 0.5f) {
    val measurer = rememberTextMeasurer(cacheSize = 1)
    val width = remember(text, style, measurer) { measurer.measure(text, style.copy(textMotion = TextMotion.Animated), maxLines = 1).size.width }
    GlassWords(
        text,
        Modifier.layout { word, constraints ->
            val placed = word.measure(constraints.copyMaxDimensions())
            val left = constraints.maxWidth * (if (layoutDirection == LayoutDirection.Rtl) 1f - at else at) - width / 2f
            layout(constraints.maxWidth, placed.height) {
                placed.placeWithLayer(floor(left).toInt(), 0) {
                    translationX = left - floor(left)
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }
        },
        style,
        maxLines = 1,
    )
}

/**
 * Returns the style with its colour drawn as an even ink, for words as heavy as an iPhone draws them: Android thickens letters by how
 * light their colour is, white ones by a twentieth, and iOS does not. The library's own words are drawn with it.
 *
 * @return The style, or this one where it names no colour.
 */
public fun TextStyle.quvenEvenInk(): TextStyle = if (color.isSpecified) copy(brush = EvenInk(color.copy(alpha = 1f)), alpha = color.alpha) else this

// The colour as one gradient over another: the platform reads the lightness of a plain colour and of a gradient, and not that of a blend.
private data class EvenInk(val color: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val plain = LinearGradientShader(Offset.Zero, Offset(1f, 0f), listOf(color, color))
        return ComposeShader(plain, plain, PorterDuff.Mode.SRC_OVER)
    }
}
