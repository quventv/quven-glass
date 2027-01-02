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
    val lens = remember { LensLift(LensMotion.Segments) }
    val current by rememberUpdatedState(selected)
    LaunchedEffect(presses, motion) {
        // The lens stays lifted until the pill reaches its option.
        val isHeld = { presses.pressed == current || presses.dragging }
        lens.follow(presses.finger, growsTo = { if (isHeld()) 1f else CrossingGrowth }) { isHeld() || motion.isCrossing }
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
            lens = lens,
            centre = { size ->
                val frame = motion.frame(rooms.height, this)
                Offset(PillInset.toPx() + (frame.left + frame.right) / 2f, size.height / 2f)
            },
            liquid = QuvenGlass.isLiquidSupported && !reduceMotion,
            isStiff = { motion.carriesBodyOf(lens) },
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
 * Returns the pill of a segmented control whose options are [optionSize], and the lens it lifts into: 24 wider and 16 taller than the pill,
 * its glass clear under the options, which stand over it as they are.
 *
 * @param optionSize The size every option takes.
 * @param colour The pill's colour; the system's grey by default.
 * @return The pill.
 */
internal fun segmentThumb(optionSize: DpSize, colour: Color = PillColour): GlassLensThumb = GlassLensThumb(
    thumb = optionSize,
    lens = DpSize(optionSize.width + LensGrowth.width, optionSize.height + LensGrowth.height),
    colour = colour,
    glass = GlassLensThumb.LensMaterial.copy(lens = GlassLensThumb.heldEdge(fold = 0.dp, gathers = true).copy(parting = 2.45.dp, partingWidth = 8.65.dp)),
    // The words under the pill stay sharp as it lifts.
    frost = 0.dp,
    give = LensGive.Segments,
)

// How far a lens that crosses by itself grows.
private const val CrossingGrowth = 0.65f

// The dark appearance: a tertiary fill and a pill 2 dp inside.
private val ControlHeight = 32.dp

// The touch target; the track stays 32 dp tall, centred in it.
private val TouchHeight = 48.dp
private val PillInset = 2.dp
private val SegmentWidth = 98.dp
private val LensGrowth = DpSize(24.dp, 16.dp)
private val TrackColour = SystemFills.Track
private val PillColour = Color(red = 240, green = 240, blue = 250, alpha = 75)

/** The damping and stiffness of the spring the pill crosses on. */
private const val SegmentDamping = 1f
private const val SegmentStiffness = 220f

/** The share of an unselected option's ink that stays while a finger is on it, and its animation. */
private const val PressedInk = 0.42f
private val PressFade = spring<Float>(dampingRatio = 1f, stiffness = 190f)
private val PressReturn = spring<Float>(dampingRatio = 1f, stiffness = 900f)

/** The dynamics of the pill, whose leading edge runs a little ahead of the other. */
private val SegmentDynamics = PillDynamics(
    SegmentDamping,
    SegmentStiffness,
    PillEdges.Stretching,
    PressSprings(spring(dampingRatio = SegmentDamping, stiffness = SegmentStiffness)),
    arrival = 24.dp,
    followsPress = false,
    trail = spring(dampingRatio = 1f, stiffness = 1200f),
)
