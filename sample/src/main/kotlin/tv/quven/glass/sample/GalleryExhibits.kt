package tv.quven.glass.sample

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.QuvenGlassButton
import tv.quven.glass.QuvenGlassButtonSize
import tv.quven.glass.QuvenGlassContainer
import tv.quven.glass.QuvenGlassIconButton
import tv.quven.glass.QuvenGlassSegmentedControl
import tv.quven.glass.QuvenGlassSlider
import tv.quven.glass.QuvenGlassStyle
import tv.quven.glass.quvenLiquidGlass

/**
 * Draws still glass of several sizes, thin and thick, round and a capsule.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.MaterialExhibit(tuning: SampleTuning) {
    // The circles stand over the capsule, inside the stage.
    Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(ExhibitGap), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(ExhibitGap), verticalAlignment = Alignment.CenterVertically) {
            MaterialSizes.forEach { side -> Glass(tuning, Modifier.size(side)) }
        }
        Glass(tuning, Modifier.size(width = CapsuleWidth, height = CapsuleHeight))
    }
}

/**
 * Draws round glass buttons of three sizes.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.GlassButtonsExhibit(tuning: SampleTuning) {
    Row(
        Modifier.align(Alignment.Center),
        horizontalArrangement = Arrangement.spacedBy(ExhibitGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ButtonFaces.forEach { (diameter, icon) ->
            SampleGlassButton(onClick = {}, tuning = tuning, diameter = diameter) { ink ->
                GlyphFace(icon, contentDescription = null, tint = ink, size = diameter * ButtonGlyphShare)
            }
        }
    }
}

/**
 * Draws a track of glass of three options over the system's segmented control of the same three, as the reference stacks
 * its density track over Apple's picker.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SegmentedExhibit(tuning: SampleTuning) {
    var held by remember { mutableIntStateOf(1) }
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ExhibitGap)) {
        SampleDensityTrack(held = held, onHold = { held = it }, tuning = tuning)
        QuvenGlassSegmentedControl(
            options = DensityGlyphs,
            selected = held,
            onSelect = { held = DensityGlyphs.indexOf(it) },
            optionWidth = PickerSegment,
            style = tuning.style,
            reduceMotion = tuning.reduceMotion,
        ) { columns, _ -> DensityGlyph(columns, SampleColors.TextHigh, Modifier.size(16.dp)) }
    }
}

/** The columns each option of the density picker lays its squares in. */
private val DensityGlyphs = listOf(3, 2, 1)

/** The width of each option of the density picker, a third of the reference's 300 less the pill's inset. */
private val PickerSegment = 98.6.dp

/**
 * Draws two circles of glass that move together until they join and apart again, over and over.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.JoiningExhibit(tuning: SampleTuning) {
    val closeness by rememberInfiniteTransition(label = "joining").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(JoiningMillis, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "closeness",
    )
    val reach = lerp(JoiningApart, JoiningTogether, closeness)
    QuvenGlassContainer(Modifier.align(Alignment.Center), style = tuning.style, spacing = JoiningSpacing) {
        Box(Modifier.size(width = JoiningApart * 2 + JoiningDiameter, height = JoiningDiameter)) {
            listOf(-1, 1).forEach { side ->
                Glass(
                    tuning,
                    Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset((side * reach.toPx()).toInt(), 0) }
                        .size(JoiningDiameter),
                )
            }
        }
    }
}

/**
 * Draws regular, clear and tinted glass two by two, each named under it.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.ClearAndTintedExhibit(tuning: SampleTuning) {
    // Two by two, so the four stand inside the stage.
    Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(ExhibitGap)) {
        GlassVariants.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(ExhibitGap), verticalAlignment = Alignment.CenterVertically) {
                pair.forEach { (name, style) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier
                                .size(VariantDiameter)
                                .quvenLiquidGlass(LocalQuvenGlassBackdrop.current, style, CircleShape, reduceMotion = tuning.reduceMotion),
                        )
                        GlassCaption(name, tuning)
                    }
                }
            }
        }
    }
}

/** The room between a page's bars and the stage's start and end edges, as the reference's bars keep it on an iPad. */
internal val PageBarMargin = 10.dp

/**
 * Draws a panel of interactive glass that lights under the finger, as the reference's interactive glass does.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.TouchLightExhibit(tuning: SampleTuning) {
    Box(
        Modifier
            .align(Alignment.Center)
            .size(TextPanelWidth, 260.dp)
            .quvenLiquidGlass(LocalQuvenGlassBackdrop.current, tuning.style.interactive(), RoundedCornerShape(32.dp), reduceMotion = tuning.reduceMotion),
        contentAlignment = Alignment.Center,
    ) {
        Text("Press and drag", color = SampleColors.TextHigh, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Draws capsule buttons of plain and prominent glass in three sizes, as the reference lays out Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.CapsuleButtonsExhibit(tuning: SampleTuning) {
    val play = rememberVectorPainter(PlayFill)
    val heart = rememberVectorPainter(Icons.Filled.Favorite)
    val down = rememberVectorPainter(ArrowDownward)
    val star = rememberVectorPainter(Icons.Filled.Star)
    // Rows short enough for the stage, as the reference lays them out.
    Column(
        Modifier.align(Alignment.Center),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ButtonRow {
            QuvenGlassButton(onClick = {}, label = "Play", reduceMotion = tuning.reduceMotion)
            QuvenGlassButton(onClick = {}, label = "Play", icon = play, reduceMotion = tuning.reduceMotion)
            QuvenGlassIconButton(onClick = {}, icon = heart, contentDescription = "Favorite", reduceMotion = tuning.reduceMotion)
        }
        ButtonRow {
            QuvenGlassButton(onClick = {}, label = "Small", size = QuvenGlassButtonSize.Small, reduceMotion = tuning.reduceMotion)
            QuvenGlassButton(onClick = {}, label = "Mini", size = QuvenGlassButtonSize.Mini, reduceMotion = tuning.reduceMotion)
        }
        ButtonRow {
            QuvenGlassButton(onClick = {}, label = "Buy", tint = SystemBlue, reduceMotion = tuning.reduceMotion)
            QuvenGlassButton(onClick = {}, label = "Download", icon = down, tint = SampleColors.Accent, reduceMotion = tuning.reduceMotion)
            QuvenGlassButton(onClick = {}, label = "Delete", tint = SystemRed, reduceMotion = tuning.reduceMotion)
        }
        ButtonRow {
            QuvenGlassButton(onClick = {}, label = "Large", size = QuvenGlassButtonSize.Large, reduceMotion = tuning.reduceMotion)
            QuvenGlassButton(onClick = {}, label = "Extra large", size = QuvenGlassButtonSize.Large, reduceMotion = tuning.reduceMotion)
        }
        QuvenGlassButton(
            onClick = {},
            label = "Prominent",
            icon = star,
            size = QuvenGlassButtonSize.Large,
            tint = SystemBlue,
            reduceMotion = tuning.reduceMotion,
        )
    }
}

/**
 * Draws a switch that is on and one that is off, each beside its name, as the reference lays out Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SwitchExhibit(tuning: SampleTuning) {
    var downloads by remember { mutableStateOf(true) }
    var subtitles by remember { mutableStateOf(false) }
    Column(Modifier.align(Alignment.Center).width(SwitchColumnWidth), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SwitchRow("Downloads", downloads, { downloads = it }, tuning)
        SwitchRow("Subtitles", subtitles, { subtitles = it }, tuning)
    }
}

/**
 * Draws a continuous slider and one with steps, as the reference lays out Apple's.
 *
 * @param tuning The live settings.
 */
@Composable
internal fun BoxScope.SliderExhibit(tuning: SampleTuning) {
    var volume by remember { mutableFloatStateOf(0.4f) }
    var rating by remember { mutableFloatStateOf(3f) }
    Column(Modifier.align(Alignment.Center).width(SliderColumnWidth), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        QuvenGlassSlider(value = volume, onValueChange = { volume = it }, reduceMotion = tuning.reduceMotion)
        QuvenGlassSlider(value = rating, onValueChange = { rating = it }, valueRange = 0f..5f, steps = 4, reduceMotion = tuning.reduceMotion)
    }
}

private val ExhibitGap = 28.dp
private val MaterialSizes = listOf(36.dp, 51.dp, 70.dp, 100.dp)
private val CapsuleWidth = 240.dp
private val CapsuleHeight = 62.dp
private val SwitchColumnWidth = 280.dp
private val SliderColumnWidth = 352.dp

private val ButtonFaces: List<Pair<Dp, ImageVector>> get() = listOf(
    46.dp to PlayFill,
    56.dp to Icons.Filled.Favorite,
    69.dp to ShareUp,
)

private const val ButtonGlyphShare = 0.42f
private const val JoiningMillis = 1800
private val JoiningDiameter = 90.dp
private val JoiningApart = 80.dp
private val JoiningTogether = 38.dp
private val JoiningSpacing = 24.dp
internal val PanelCornerRadius = 28.dp
private val VariantDiameter = 100.dp
private val SystemRed = Color(0xFFFF453A)

private val GlassVariants: List<Pair<String, QuvenGlassStyle>> = listOf(
    "Regular" to QuvenGlassStyle.Standard,
    "Clear" to QuvenGlassStyle.Clear,
    "Tinted" to QuvenGlassStyle.Standard.tinted(SampleColors.Accent),
    "Clear, tinted" to QuvenGlassStyle.Clear.copy(tint = Color(0x662979FF)),
)

/** The width of the panels of the text menu and the touch light, as the reference sizes them. */
internal val TextPanelWidth = 440.dp
