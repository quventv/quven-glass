package tv.quven.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Draws Apple's segmented control as it stands in a page's content: a flat track of grey, not glass, holding its options
 * side by side, the chosen one on a lighter pill. Pressed, dragged or sent to another option, the pill lifts into a lens
 * of clear glass, taller than the track, which bends the options under it as it travels and settles back into the pill
 * once it rests, as the system's control does. The track is 32 dp tall and centred in a control 48 dp tall, so each
 * option is a touch target Android's accessibility checks accept. For a control of glass in a bar, such as a toolbar's,
 * use [QuvenGlassSegmentedTrack].
 *
 * @param T The type of an option.
 * @param options The options, in the order they stand.
 * @param selected The index of the chosen option, or a negative value for none.
 * @param onSelect Invoked with an option pressed, or dragged to and let go over.
 * @param modifier Modifier applied to the control.
 * @param optionWidth The width of the pill; an option takes 4 more, 2 on either side of it.
 * @param style The material; the pill crosses on the system control's own spring whatever its slide.
 * @param reduceMotion Whether motion is reduced: the pill then slides without lifting into a lens.
 * @param role The role every option reads as: [Role.Tab] where the options switch between views, [Role.RadioButton]
 * where they choose a value.
 * @param pillColour The pill's colour: the system's grey, or an application's accent where the chosen option is lit.
 * @param optionModifier Returns the modifier applied to one option's node, such as its test tag.
 * @param option Draws one option, centred in its room and told whether it is chosen; it answers no press of its own.
 */
@Composable
public fun <T> QuvenGlassSegmentedControl(
    options: List<T>,
    selected: Int,
    onSelect: (option: T) -> Unit,
    modifier: Modifier = Modifier,
    optionWidth: Dp = SegmentWidth,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    reduceMotion: Boolean = false,
    role: Role = Role.Tab,
    pillColour: Color = PillColour,
    optionModifier: (option: T) -> Modifier = { Modifier },
    option: @Composable (option: T, selected: Boolean) -> Unit,
) {
    val optionSize = DpSize(optionWidth, ControlHeight - PillInset * 2)
    val presses = remember { GlassTrackPresses() }
    val rooms = remember(options.size, optionSize) { OptionRooms.alike(options.size, optionSize, gap = PillInset * 2) }
    presses.lay(rooms, PillInset, LocalDensity.current)
    val motion = rememberTrackedPillMotion(presses, selected, rooms, SegmentDynamics, reduceMotion)
    val answer = rememberDragAnswer(options, onSelect)
    val lens = remember { LensLift() }
    val current by rememberUpdatedState(selected)
    LaunchedEffect(presses, motion) {
        // The selected option lifts under a finger; the lens stays lifted all the way across to another and settles as it arrives.
        snapshotFlow { presses.pressed == current || presses.dragging || motion.isCrossing }
            .distinctUntilChanged()
            .collectLatest { lens.follow(it) }
    }
    val thumb = remember(optionSize, pillColour) { segmentThumb(optionSize, pillColour) }
    Box(
        modifier
            .height(TouchHeight)
            .width((optionWidth + PillInset * 2) * options.size)
            .glassTrackPresses(presses, answer),
    ) {
        LensTrack(
            thumb = thumb,
            lift = { lens.value },
            centre = { size ->
                val frame = motion.frame(rooms.height, this)
                Offset(PillInset.toPx() + (frame.left + frame.right) / 2f, size.height / 2f)
            },
            liquid = QuvenGlass.isLiquidSupported && !reduceMotion,
            content = {
                Row {
                    options.forEachIndexed { index, item ->
                        val chosen = index == selected
                        Segment(
                            waits = presses.pressed == index && !chosen,
                            Modifier
                                .size(optionWidth + PillInset * 2, TouchHeight)
                                .then(optionModifier(item))
                                .selectable(chosen, interactionSource = null, indication = null, role = role) { onSelect(item) },
                        ) { option(item, chosen) }
                    }
                }
            },
        ) { drawSegmentsTrack() }
    }
}

/** Draws an option in its room, its ink fading while a finger [waits] on it to be chosen. */
@Composable
private fun Segment(waits: Boolean, modifier: Modifier, option: @Composable () -> Unit) {
    val faded by animateFloatAsState(if (waits) 1f else 0f, if (waits) PressFade else PressReturn, label = "pressed option")
    Box(modifier, contentAlignment = Alignment.Center) { Box(Modifier.graphicsLayer { alpha = lerp(1f, PressedInk, faded) }) { option() } }
}

private fun DrawScope.drawSegmentsTrack() {
    val track = Size(size.width, ControlHeight.toPx())
    drawRoundRect(TrackColour, Offset(0f, (size.height - track.height) / 2f), track, CornerRadius(track.height / 2f))
}

/**
 * Returns the pill of a segmented control whose options are [optionSize], and the lens it lifts into, as measured on
 * Apple's: the lens 24 wider and 16 taller than the pill, its glass clear under the options, which stand over it as they are.
 *
 * @param optionSize The size every option takes.
 * @param colour The pill's colour; the system's grey by default.
 * @return The pill.
 */
internal fun segmentThumb(optionSize: DpSize, colour: Color = PillColour): GlassLensThumb = GlassLensThumb(
    thumb = optionSize,
    lens = DpSize(optionSize.width + LensGrowth.width, optionSize.height + LensGrowth.height),
    colour = colour,
    glass = GlassLensThumb.LensMaterial.copy(
        rim = GlassLensThumb.LensMaterial.rim.copy(shines = 0.83f),
        lens = GlassLensThumb.heldEdge(fold = 0.dp, gathers = true).copy(parting = 2.4.dp, partingWidth = 9.dp),
    ),
    // The words under the pill stay sharp as it turns into its lens.
    frost = 0.dp,
)

// Measured on the system's segmented control on an iPad, in the dark appearance: the track is the system's tertiary
// fill, the pill about a quarter of white 2 inside it; its lens, on an iPhone with iOS 27, is 24 wider and 16 taller.
private val ControlHeight = 32.dp

// The room a press has, whatever the track draws: Android's accessibility guidance asks for 48 dp, and the track
// stays Apple's 32 dp, centred in it.
private val TouchHeight = 48.dp
private val PillInset = 2.dp
private val SegmentWidth = 98.dp
private val LensGrowth = DpSize(24.dp, 16.dp)
private val TrackColour = SystemFills.Track
private val PillColour = Color(red = 240, green = 240, blue = 250, alpha = 75)

/** The damping and stiffness of the spring the pill crosses on, read on an iPhone with iOS 27. */
private const val SegmentDamping = 1f
private const val SegmentStiffness = 390f

/** How much of an option's ink stays while a finger is on it and it is not the selected one, and how it goes and comes back. */
private const val PressedInk = 0.42f
private val PressFade = spring<Float>(dampingRatio = 1f, stiffness = 190f)
private val PressReturn = spring<Float>(dampingRatio = 1f, stiffness = 900f)

/** How the system's pill moves: once an option is chosen, its leading edge a little ahead of the other. */
private val SegmentDynamics = PillDynamics(
    SegmentDamping,
    SegmentStiffness,
    PillEdges.Stretching,
    PressSprings(spring(dampingRatio = SegmentDamping, stiffness = SegmentStiffness)),
    followsPress = false,
)
