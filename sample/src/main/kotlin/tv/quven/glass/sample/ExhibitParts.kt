package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassStyle
import tv.quven.glass.QuvenGlassSwitch
import tv.quven.glass.quvenLiquidGlass
import tv.quven.glass.rememberQuvenGlassAppearance

/**
 * Lays out a switch at the end of a row holding its name.
 *
 * @param name The switch's name.
 * @param checked Whether the switch is on.
 * @param onCheckedChange Invoked with the switch's new state.
 * @param tuning The live settings.
 */
@Composable
internal fun SwitchRow(name: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tuning: SampleTuning) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        GlassCaption(name, tuning)
        QuvenGlassSwitch(checked = checked, onCheckedChange = onCheckedChange, reduceMotion = tuning.reduceMotion)
    }
}

/**
 * Lays out a row of buttons, centred on one another.
 *
 * @param content The buttons.
 */
@Composable
internal fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

/**
 * Draws a short name on a capsule of glass, readable over any content.
 *
 * @param text The name.
 * @param tuning The live settings.
 */
@Composable
internal fun GlassCaption(text: String, tuning: SampleTuning) {
    val appearance = rememberQuvenGlassAppearance()
    Text(
        text,
        color = appearance.contentColor(SampleColors.TextHigh, SampleColors.TextHighOnLight),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .quvenLiquidGlass(
                LocalQuvenGlassBackdrop.current,
                QuvenGlassStyle.Standard,
                CircleShape,
                reduceMotion = tuning.reduceMotion,
                appearance = appearance,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Draws the card of an exhibit the library does not draw yet, pointing to the reference that shows Apple's element.
 *
 * @param exhibit The exhibit.
 * @param tuning The live settings.
 * @param modifier Modifier applied to the card.
 */
@Composable
internal fun PendingExhibitCard(exhibit: Exhibit, tuning: SampleTuning, modifier: Modifier = Modifier) {
    Column(
        modifier
            .widthIn(max = PendingCardWidth)
            .quvenLiquidGlass(
                backdrop = LocalQuvenGlassBackdrop.current,
                style = tuning.style,
                shape = RoundedCornerShape(PanelCornerRadius),
                reduceMotion = tuning.reduceMotion,
            )
            .padding(PendingCardPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(exhibit.status.label, color = exhibit.status.color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(exhibit.title, color = SampleColors.TextHigh, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "The iOS reference shows Apple's element under the same name.",
            color = SampleColors.TextHigh.copy(alpha = 0.8f),
            fontSize = 15.sp,
        )
    }
}

/**
 * Draws still glass of the live material.
 *
 * @param tuning The live settings.
 * @param modifier Modifier applied to the glass, which sizes it.
 */
@Composable
internal fun Glass(tuning: SampleTuning, modifier: Modifier) {
    Box(modifier.quvenLiquidGlass(LocalQuvenGlassBackdrop.current, tuning.style, CircleShape, reduceMotion = tuning.reduceMotion))
}

private val PendingCardWidth = 440.dp
private val PendingCardPadding = 28.dp

/** Gets whether the gallery is being recorded, which draws the marks a capture follows. */
internal val LocalCaptureMarks: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * Draws, while the gallery is recorded, a mark of pure green a capture follows, as the reference marks the system's
 * elements.
 *
 * @param modifier Modifier applied to the mark.
 */
@Composable
internal fun CaptureMark(modifier: Modifier) {
    if (LocalCaptureMarks.current) Box(modifier.padding(8.dp).size(8.dp).background(Color(0xFF00FF00)))
}
