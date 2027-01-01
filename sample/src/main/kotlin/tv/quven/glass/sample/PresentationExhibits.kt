package tv.quven.glass.sample

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.quven.glass.QuvenGlassAlert
import tv.quven.glass.QuvenGlassAlertAction
import tv.quven.glass.QuvenGlassAlertRole
import tv.quven.glass.QuvenGlassButton
import tv.quven.glass.QuvenGlassButtonSize
import tv.quven.glass.QuvenGlassMorph
import tv.quven.glass.QuvenGlassMorphPlacement
import tv.quven.glass.QuvenGlassPopover
import tv.quven.glass.QuvenGlassSheet
import tv.quven.glass.QuvenGlassSlider
import tv.quven.glass.QuvenGlassSwitch
import tv.quven.glass.quvenGlassAnchor
import tv.quven.glass.rememberQuvenGlassMorphState

/**
 * Draws a gear that opens into a panel of the material's settings, as one piece of glass, laid out as the reference
 * lays out its own.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.MorphingPanelExhibit(tuning: SampleTuning) {
    val morph = rememberQuvenGlassMorphState()
    var open by remember { mutableStateOf(false) }
    var gear by remember { mutableStateOf(Rect.Zero) }
    SampleGlassButton(
        onClick = { open = true },
        tuning = tuning,
        modifier = Modifier.align(Alignment.TopStart).onPlaced { gear = it.boundsInParent() },
        shown = !morph.isShown,
    ) { ink -> GlyphFace(Icons.Filled.Settings, contentDescription = "Tune", tint = ink) }
    if (open) {
        Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null) { open = false })
    }
    QuvenGlassMorph(
        state = morph,
        expanded = open,
        anchor = gear,
        width = PanelWidth,
        placement = QuvenGlassMorphPlacement.hangingFromTopLeft(),
        modifier = Modifier.matchParentSize(),
        style = tuning.style,
        cornerRadius = PanelCornerRadius,
        reduceMotion = tuning.reduceMotion,
        face = { GlyphFace(Icons.Filled.Settings, contentDescription = null) },
    ) {
        MaterialPanel(tuning, onDone = { open = false })
    }
}

/**
 * Draws the morphing panel's content: a title beside Done, switches for Liquid Glass and reduced motion, and a blur
 * slider, at the sizes and colours of the reference's system controls.
 *
 * @param tuning The live settings the switches change.
 * @param onDone Invoked when Done is pressed.
 */
@Composable
private fun MaterialPanel(tuning: SampleTuning, onDone: () -> Unit) {
    var blur by remember { mutableFloatStateOf(0.5f) }
    Column(Modifier.padding(PanelPadding), verticalArrangement = Arrangement.spacedBy(PanelRowGap)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Material", style = PanelTitle, modifier = Modifier.weight(1f))
            Text("Done", style = PanelBody, color = SystemBlue, modifier = Modifier.clickable(role = Role.Button, onClick = onDone))
        }
        PanelSwitch("Liquid glass", tuning.liquid, tuning) { tuning.liquid = it }
        PanelSwitch("Reduce motion", tuning.reduceMotion, tuning) { tuning.reduceMotion = it }
        Text("Blur", style = PanelBody, color = SystemSecondaryLabel)
        QuvenGlassSlider(value = blur, onValueChange = { blur = it }, reduceMotion = tuning.reduceMotion)
    }
}

/**
 * Draws a setting that is on or off: its name beside a glass switch.
 *
 * @param name The setting's name.
 * @param checked Whether the setting is on.
 * @param tuning The live settings.
 * @param onCheckedChange Invoked with the setting's new state.
 */
@Composable
private fun PanelSwitch(name: String, checked: Boolean, tuning: SampleTuning, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = PanelBody, modifier = Modifier.weight(1f))
        QuvenGlassSwitch(checked = checked, onCheckedChange = onCheckedChange, reduceMotion = tuning.reduceMotion)
    }
}

/**
 * Draws a button that opens a popover pointing at it, as the reference opens Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.PopoverExhibit(tuning: SampleTuning) {
    val state = rememberQuvenGlassMorphState()
    var shown by remember { mutableStateOf(false) }
    QuvenGlassButton(
        onClick = { shown = true },
        label = "Show popover",
        size = QuvenGlassButtonSize.Large,
        modifier = Modifier.align(Alignment.Center).quvenGlassAnchor(state),
        reduceMotion = tuning.reduceMotion,
    )
    QuvenGlassPopover(state, expanded = shown, onDismissRequest = { shown = false }, modifier = Modifier.width(280.dp)) {
        // Lines of 22, centred in the panel.
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Popover", color = SampleColors.TextHigh, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("A panel that points at its control.", color = SampleColors.TextMedium, fontSize = 17.sp, lineHeight = 22.sp)
            }
            CaptureMark(Modifier.align(Alignment.TopEnd))
        }
    }
}

/**
 * Draws a button that raises a sheet, as the reference raises Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SheetExhibit(tuning: SampleTuning) {
    var shown by remember { mutableStateOf(false) }
    QuvenGlassButton(
        onClick = { shown = true },
        label = "Show sheet",
        size = QuvenGlassButtonSize.Large,
        modifier = Modifier.align(Alignment.Center),
        reduceMotion = tuning.reduceMotion,
    )
    if (shown) {
        QuvenGlassSheet(onDismissRequest = { shown = false }, modifier = Modifier.padding(horizontal = 24.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Column {
                    Text("Sheet", color = SampleColors.TextHigh, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text("Drag it up to full height to see it turn opaque.", color = SampleColors.TextMedium, fontSize = 17.sp)
                }
                CaptureMark(Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

/**
 * Draws a button that raises an alert asking to remove a collection, as the reference raises Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.AlertExhibit(tuning: SampleTuning) {
    var shown by remember { mutableStateOf(false) }
    QuvenGlassButton(
        onClick = { shown = true },
        label = "Show alert",
        size = QuvenGlassButtonSize.Large,
        modifier = Modifier.align(Alignment.Center),
        reduceMotion = tuning.reduceMotion,
    )
    if (shown) {
        QuvenGlassAlert(
            title = "Remove this collection?",
            message = "Its titles stay in the library.",
            actions = listOf(
                QuvenGlassAlertAction("Cancel", { shown = false }, QuvenGlassAlertRole.Cancel),
                QuvenGlassAlertAction("Remove", { shown = false }, QuvenGlassAlertRole.Destructive),
            ),
            onDismissRequest = { shown = false },
        )
    }
}

private val PanelWidth = 340.dp

/** The colour of the system's secondary text over dark content. */
private val SystemSecondaryLabel = Color(0x99EBEBF5)

/** The inset of the morphing panel's content. */
private val PanelPadding = 20.dp

/** The space between the morphing panel's rows. */
private val PanelRowGap = 14.dp

/** The system's body text: 17 points on lines of 22, with none of Material's added tracking. */
private val PanelBody = TextStyle(color = SampleColors.TextHigh, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp)

/** The morphing panel's title, as the reference sets it: 20 points, semibold, on lines of 24. */
private val PanelTitle = PanelBody.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
