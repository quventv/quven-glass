package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                    .offset(x = BadgeOffset, y = -BadgeRise)
                    .defaultMinSize(minWidth = BadgeHeight, minHeight = BadgeHeight)
                    .background(color, CircleShape)
                    .padding(horizontal = BadgeInset),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).merge(textStyle), maxLines = 1)
            }
        }
    }
}

private val BadgeHeight = 16.dp
private val BadgeInset = 5.dp
private val BadgeOffset = 10.dp
private val BadgeRise = 8.dp
private val BadgeColor = Color(0xFFFF4245)
