package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Stands Apple's red badge at the upper end corner of what [content] draws, as on a tab or a toolbar button.
 *
 * @param text The badge's words, a count or a short word; `null` draws no badge.
 * @param modifier Modifier applied to the whole.
 * @param color The badge's colour.
 * @param textStyle The style of the words, merged over the system's.
 * @param content What carries the badge.
 */
@Composable
public fun QuvenGlassBadgedBox(
    text: String?,
    modifier: Modifier = Modifier,
    color: Color = BadgeColor,
    textStyle: TextStyle = TextStyle.Default,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        content()
        if (text != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .overTheCorner()
                    .defaultMinSize(minWidth = BadgeHeight, minHeight = BadgeHeight)
                    .background(color, CircleShape)
                    .padding(horizontal = BadgeInset),
                contentAlignment = Alignment.Center,
            ) {
                GlassWords(text, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium).merge(textStyle), maxLines = 1)
            }
        }
    }
}

// The badge grows away from the corner: it starts at one place whatever it says.
private fun Modifier.overTheCorner(): Modifier = layout { measurable, constraints ->
    val badge = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(0, 0) { badge.placeRelative(-BadgeOverlap.roundToPx(), -BadgeRise.roundToPx()) }
}

// Read on the tab bar of an iPhone with iOS 27.
private val BadgeHeight = 18.33.dp
private val BadgeInset = 4.8.dp
private val BadgeOverlap = 4.8.dp
private val BadgeRise = 5.67.dp
private val BadgeColor = Color(0xFFFF4245)
