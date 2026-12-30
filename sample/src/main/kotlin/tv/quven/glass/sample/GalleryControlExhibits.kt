package tv.quven.glass.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.quven.glass.QuvenGlassActivityIndicator
import tv.quven.glass.QuvenGlassActivityIndicatorSize
import tv.quven.glass.QuvenGlassAlertAction
import tv.quven.glass.QuvenGlassAlertRole
import tv.quven.glass.QuvenGlassBadgedBox
import tv.quven.glass.QuvenGlassButton
import tv.quven.glass.QuvenGlassButtonSize
import tv.quven.glass.QuvenGlassCircularGauge
import tv.quven.glass.QuvenGlassConfirmationDialog
import tv.quven.glass.QuvenGlassDatePicker
import tv.quven.glass.QuvenGlassDisclosureGroup
import tv.quven.glass.QuvenGlassGauge
import tv.quven.glass.QuvenGlassGaugeStyle
import tv.quven.glass.QuvenGlassPageControl
import tv.quven.glass.QuvenGlassProgressBar
import tv.quven.glass.QuvenGlassPullToRefresh
import tv.quven.glass.QuvenGlassStepper
import tv.quven.glass.QuvenGlassSwipeAction
import tv.quven.glass.QuvenGlassSwipeActions
import tv.quven.glass.QuvenGlassTextField
import tv.quven.glass.QuvenGlassWheelPicker

/** The plain ground the system's controls that stand on no glass are shown over, as the reference shows them. */
@Composable
private fun BoxScope.ControlStage(content: @Composable () -> Unit) {
    Box(Modifier.matchParentSize().bleed(StageInset).background(Color.Black), contentAlignment = Alignment.Center) {
        Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

/** Draws the activity indicator's three sizes over two progress bars. */
@Composable
internal fun BoxScope.ActivityExhibit() = ControlStage {
    Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
        QuvenGlassActivityIndicator()
        QuvenGlassActivityIndicator(size = QuvenGlassActivityIndicatorSize.Large)
        QuvenGlassActivityIndicator(size = QuvenGlassActivityIndicatorSize.Small)
    }
    QuvenGlassProgressBar(progress = { 0.4f })
    QuvenGlassProgressBar(progress = { 0.4f }, color = Color(0xFFFF9230))
}

/** Draws a stepper beside what it counts, over a page control. */
@Composable
internal fun BoxScope.StepperExhibit() = ControlStage {
    var copies by remember { mutableIntStateOf(3) }
    var page by remember { mutableIntStateOf(1) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Copies: $copies", color = Color.White, fontSize = 17.sp, modifier = Modifier.weight(1f))
        QuvenGlassStepper({ copies-- }, { copies++ }, "Fewer copies", "More copies", canDecrement = copies > 0, canIncrement = copies < 9)
    }
    QuvenGlassPageControl(count = 5, current = page, onSelect = { page = it })
}

/** Draws the linear gauge over the two circular ones. */
@Composable
internal fun BoxScope.GaugeExhibit() = ControlStage {
    QuvenGlassGauge(0.4f, label = "Disk", valueLabel = "40%")
    Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        QuvenGlassCircularGauge(0.4f, "40", label = "CPU")
        QuvenGlassCircularGauge(0.7f, "70", style = QuvenGlassGaugeStyle.Capacity)
    }
}

/** Draws a text field over a disclosure group and a badged bell. */
@Composable
internal fun BoxScope.FieldExhibit() = ControlStage {
    var name by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    QuvenGlassTextField(name, { name = it }, placeholder = "Server name")
    QuvenGlassDisclosureGroup("Advanced", open, { open = it }) { Text("Hidden", color = Color.White, fontSize = 17.sp) }
    QuvenGlassBadgedBox("3") { Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = Color.White, modifier = Modifier.size(28.dp)) }
}

/** Draws a wheel of the hours of a day. */
@Composable
internal fun BoxScope.WheelExhibit() = ControlStage {
    var hour by remember { mutableIntStateOf(7) }
    QuvenGlassWheelPicker((0..23).toList(), hour, { hour = it })
}

/** Draws the graphical date picker. */
@Composable
internal fun BoxScope.DateExhibit() {
    var day by remember { mutableStateOf(LocalDate.of(2026, 12, 31)) }
    Box(Modifier.matchParentSize().bleed(StageInset).background(Color.Black), contentAlignment = Alignment.Center) {
        QuvenGlassDatePicker(day, { day = it }, "Previous month", "Next month", Modifier.width(300.dp), today = LocalDate.of(2026, 12, 30))
    }
}

/** Draws rows that swipe aside to their actions. */
@Composable
internal fun BoxScope.SwipeExhibit() = ControlStage {
    listOf("The Glasshouse Affair", "Glass Orchard", "Solstice").forEach { title ->
        QuvenGlassSwipeActions(
            listOf(QuvenGlassSwipeAction("Delete", Color(0xFFFF4245)) {}, QuvenGlassSwipeAction("Share", Color(0xFF8E8E93)) {}),
            modifier = Modifier.height(52.dp),
        ) {
            Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                Text(title, color = Color.White, fontSize = 17.sp)
            }
        }
    }
}

/** Draws a list that is pulled down to read again. */
@Composable
internal fun BoxScope.PullExhibit() {
    var reading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.matchParentSize().bleed(StageInset).background(Color.Black)) {
        QuvenGlassPullToRefresh(reading, {
            reading = true
            scope.launch {
                delay(PullReadingMillis)
                reading = false
            }
        }, refreshingLabel = "Refreshing") {
            LazyColumn(Modifier.fillMaxSize()) {
                items(20) { index -> Text("Row ${index + 1}", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(16.dp)) }
            }
        }
    }
}

/** Draws a button that raises a confirmation of a removal. */
@Composable
internal fun BoxScope.ConfirmationExhibit(tuning: SampleTuning) {
    var shown by remember { mutableStateOf(false) }
    QuvenGlassButton(
        onClick = { shown = true },
        label = "Show confirmation",
        size = QuvenGlassButtonSize.Large,
        modifier = Modifier.align(Alignment.Center),
        reduceMotion = tuning.reduceMotion,
    )
    if (shown) {
        QuvenGlassConfirmationDialog(
            title = "Remove this collection?",
            message = "Its titles stay in the library.",
            actions = listOf(QuvenGlassAlertAction("Remove", { shown = false }, QuvenGlassAlertRole.Destructive)),
            onDismissRequest = { shown = false },
        )
    }
}

private const val PullReadingMillis = 2000L
