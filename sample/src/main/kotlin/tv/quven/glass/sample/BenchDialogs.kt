package tv.quven.glass.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.compose.ui.unit.sp
import tv.quven.glass.QuvenGlassAlert
import tv.quven.glass.QuvenGlassAlertAction
import tv.quven.glass.QuvenGlassAlertRole
import tv.quven.glass.QuvenGlassButton
import tv.quven.glass.QuvenGlassButtonSize
import tv.quven.glass.QuvenGlassConfirmationDialog
import tv.quven.glass.QuvenGlassPopover
import tv.quven.glass.QuvenGlassSheet
import tv.quven.glass.QuvenGlassSheetDetent
import tv.quven.glass.quvenEvenInk
import tv.quven.glass.quvenGlassAnchor
import tv.quven.glass.rememberQuvenGlassMorphState

// Confirmations with a title alone.
@Composable
internal fun BenchAsks() {
    BenchAsk("Short", 24, "Remove?", "Remove")
    BenchAsk("Long", 150, "Remove this collection and every title it holds?", "Remove")
    BenchAsk("Two", 280, "Remove this collection?", "Remove", "Remove with files")
}

@Composable
private fun BenchAsk(name: String, x: Int, title: String, vararg actions: String) {
    var asks by remember { mutableStateOf(false) }
    val asking = rememberQuvenGlassMorphState()
    Opener(name, Modifier.at(x, 90).quvenGlassAnchor(asking)) { asks = true }
    QuvenGlassConfirmationDialog(
        state = asking,
        expanded = asks,
        title = title,
        actions = actions.map { QuvenGlassAlertAction(it, { asks = false }, QuvenGlassAlertRole.Destructive) },
        onDismissRequest = { asks = false },
        textStyle = BenchText,
    )
}

@Composable
internal fun BenchDialogs(detents: List<QuvenGlassSheetDetent>) {
    var alert by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    var popover by remember { mutableStateOf(false) }
    val point = rememberQuvenGlassMorphState()
    val asking = rememberQuvenGlassMorphState()
    Opener("Alert", Modifier.at(24, 90)) { alert = true }
    Opener("Confirm", Modifier.at(150, 90).quvenGlassAnchor(asking)) { confirmation = true }
    Opener("Sheet", Modifier.at(280, 90)) { sheet = true }
    Opener("Popover", Modifier.at(150, 440).quvenGlassAnchor(point)) { popover = true }
    if (alert) {
        QuvenGlassAlert(
            title = "Remove this collection?",
            message = "Its titles stay in the library.",
            actions = listOf(
                QuvenGlassAlertAction("Cancel", { alert = false }, QuvenGlassAlertRole.Cancel),
                QuvenGlassAlertAction("Remove", { alert = false }, QuvenGlassAlertRole.Destructive),
            ),
            onDismissRequest = { alert = false },
        )
    }
    QuvenGlassConfirmationDialog(
        state = asking,
        expanded = confirmation,
        title = "Remove this collection?",
        actions = listOf(QuvenGlassAlertAction("Remove", { confirmation = false }, QuvenGlassAlertRole.Destructive)),
        onDismissRequest = { confirmation = false },
        message = "Its titles stay in the library.",
        textStyle = BenchText,
    )
    if (sheet) {
        QuvenGlassSheet(onDismissRequest = { sheet = false }, detents = detents) {
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText("Sheet", style = BenchText.copy(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold).quvenEvenInk())
                BasicText("Drag it up to full height.", style = BenchText.copy(color = Secondary, fontSize = 17.sp).quvenEvenInk())
            }
        }
    }
    QuvenGlassPopover(point, popover, { popover = false }, Modifier.width(280.dp)) {
        Column(Modifier.padding(start = 18.dp, top = 18.67.dp, end = 20.dp, bottom = 20.dp).fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            // As wide as its longest line.
            Column(Modifier.width(174.dp), Arrangement.spacedBy(10.dp)) {
                BasicText("Popover", style = BenchText.copy(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold).quvenEvenInk())
                BasicText("A panel that points at its control.", style = BenchText.copy(color = Secondary, fontSize = 17.sp).quvenEvenInk())
            }
        }
    }
}

@Composable
private fun Opener(name: String, modifier: Modifier, onClick: () -> Unit) =
    QuvenGlassButton(onClick, name, modifier, size = QuvenGlassButtonSize.Large, textStyle = BenchText)

private val Secondary = Color.White.copy(alpha = 0.6f)
