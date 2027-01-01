package tv.quven.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * An action of a [MenuPalette]: its name, its glyph and what choosing it runs.
 *
 * @property label The action's name.
 * @property icon The action's glyph.
 * @property run Runs the action.
 */
internal class PaletteAction(val label: String, val icon: Painter, val run: () -> Unit)

/**
 * Draws actions side by side across a [QuvenGlassMenu], each glyph over its name in small type, as an expanded edit menu
 * heads its entries with the clipboard's actions. A press lights the action's cell; a choice closes the menu.
 *
 * @param actions The actions, in the order they stand.
 * @param modifier Modifier applied to the row.
 */
@Composable
internal fun MenuPalette(actions: List<PaletteAction>, modifier: Modifier = Modifier) {
    val menu = LocalOpenMenu.current
    val metrics = menu.metrics
    Row(modifier.fillMaxWidth().height(metrics.paletteHeight).padding(horizontal = metrics.paletteInset)) {
        actions.forEach { action ->
            val presses = remember { MutableInteractionSource() }
            val pressed by presses.collectIsPressedAsState()
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind { if (pressed) drawRoundRect(menu.colors.highlight, cornerRadius = CornerRadius(PaletteCorner.toPx())) }
                    .clickable(interactionSource = presses, indication = null, role = Role.Button) {
                        action.run()
                        menu.onChosen()
                    },
            ) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = metrics.paletteIconCentre - metrics.iconSize / 2)) {
                    MenuGlyph(action.icon, menu.colors.label, Modifier.testTag(PaletteGlyphTag))
                }
                GlassWords(
                    action.label,
                    Modifier.align(Alignment.TopCenter).padding(top = metrics.paletteLabelCentre - PaletteLabelLine / 2),
                    style = menu.textStyle.merge(
                        TextStyle(
                            color = menu.colors.label,
                            fontSize = metrics.paletteLabelSize,
                            fontWeight = FontWeight.Medium,
                            lineHeight = PaletteLabelLine.value.sp,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val PaletteLabelLine = 14.dp
private val PaletteCorner = 12.dp
