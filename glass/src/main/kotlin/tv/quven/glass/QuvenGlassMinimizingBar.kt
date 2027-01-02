package tv.quven.glass

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws a phone's tab bar that minimizes while its content scrolls down, as Apple's tab bar does on a phone: the capsule
 * of tabs folds into a circle at its start, carrying the held tab's glyph to its middle, and sinks a little into the bar;
 * the tabs' faces blur and fade where they stand. Pressing the circle, or the content returning to its top, unfolds it again.
 * Given more room than the bar's width, as on a tablet, the resting bar stands centred in it and the minimized circle
 * travels to its start; given the bar's own width it keeps its place,
 * so what stands beside it does not move. An [accessory], such as a player's controls,
 * stands on its own glass above the bar, as wide as it, and comes down beside the circle, under the bar's glass, while
 * the bar is minimized.
 *
 * @param minimized Whether the bar stands minimized, such as [QuvenGlassBarMinimizer.minimized] reports.
 * @param onExpand Invoked when the minimized bar is pressed.
 * @param tabsWidth The width of the capsule of tabs.
 * @param height The height of the bar.
 * @param heldCentre The centre of the held tab's glyph in the capsule of tabs, from its top start corner.
 * @param modifier Modifier applied to the bar.
 * @param style The material.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced: the bar then turns on a short ease instead of its spring.
 * @param leaning Reads how far the scrolling has drawn the resting bar towards folding, from 0 to 1, such as [QuvenGlassBarMinimizer.leaning]
 * reports: the bar and its accessory draw in a little with the content.
 * @param tabs Draws the capsule of tabs at rest, its own glass, filling the room it is given.
 * @param tabsFace Draws the tabs' faces while they fold or unfold, without the held tab's glyph, which [heldGlyph] draws
 * instead, and without a platter, which the bar keeps under it; they answer no press, which belongs to the folded tabs.
 * @param heldGlyph Draws the held tab's glyph, centred in the square it is given.
 * @param accessory Draws the accessory's content in a row filling its capsule, or `null` for none.
 * @param appearance The appearance the folding glass reports to what it draws, or `null` for one of its own.
 */
@Composable
public fun QuvenGlassMinimizingBar(
    minimized: Boolean,
    onExpand: () -> Unit,
    tabsWidth: Dp,
    height: Dp,
    heldCentre: DpOffset,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    leaning: () -> Float = { 0f },
    tabs: @Composable () -> Unit,
    tabsFace: @Composable RowScope.() -> Unit,
    heldGlyph: @Composable BoxScope.() -> Unit,
    appearance: QuvenGlassAppearance? = null,
    accessory: (@Composable RowScope.() -> Unit)? = null,
) {
    val motion = remember { BarFold(minimized) }
    LaunchedEffect(minimized, reduceMotion) { motion.turn(minimized, reduceMotion) }
    val leans by rememberUpdatedState(leaning)
    LaunchedEffect(motion, reduceMotion) { if (!reduceMotion) motion.lean { leans() } }
    val density = LocalDensity.current
    val fold = remember(tabsWidth, height, density) {
        val width = with(density) { tabsWidth.toPx() }
        val tall = with(density) { height.toPx() }
        val inset = with(density) { BarSinkInset.toPx() }
        return@remember { minimizingBarFold(motion.tabs, width, tall, inset) }
    }
    // Derived state composes at either end and never on the way.
    val atRest by remember(minimized) { derivedStateOf { motion.tabs == 0f && !minimized } }
    val item = remember(style) { style.forButtons() }
    val bar = remember(style) { style.forTracks() }
    BarWithAccessory(
        BarAccessory(style, backdrop, reduceMotion, content = accessory),
        height,
        place = motion::accessory,
        modifier.graphicsLayer {
            scaleX = motion.scale
            scaleY = motion.scale
        },
        startIn = { room, own -> minimizedBarStart(motion.tabs, room, own) },
    ) {
        QuvenGlassContainer(style = bar, backdrop = backdrop) {
            FoldingBar(fold) {
                FoldingTabs(
                    atRest = atRest,
                    onPress = onExpand,
                    material = item,
                    backdrop = backdrop,
                    reduceMotion = reduceMotion,
                    fold = fold,
                    progress = motion::tabs,
                    platterGrowth = motion::platter,
                    heldCentre = heldCentre,
                    tabs = tabs,
                    tabsFace = tabsFace,
                    heldGlyph = heldGlyph,
                    appearance = appearance,
                )
            }
        }
    }
}

/** Lays the folding tabs out where [fold] places them, in a box as large as the resting bar. */
@Composable
private fun FoldingBar(fold: () -> TabsFold, tabs: @Composable () -> Unit) {
    Layout(tabs) { measurables, _ ->
        val shown = fold()
        val folding = measurables[0].measure(fixed(shown.tabs.width, shown.tabs.height))
        layout(shown.facesSize.width.roundToInt(), shown.facesSize.height.roundToInt()) {
            folding.placeRelative(shown.tabs.left.roundToInt(), shown.tabs.top.roundToInt())
        }
    }
}

/**
 * Returns the tabs [progress] of the way from rest to minimized, as Apple's tab bar draws them: their faces keep their size, blurring and
 * fading halfway.
 *
 * @param progress How far the tabs have closed, from 0 to 1.
 * @param tabsWidth The width of the resting capsule of tabs.
 * @param height The bar's height.
 * @param inset How far the minimized circle sinks into the bar from every side.
 * @return The fold.
 */
internal fun minimizingBarFold(progress: Float, tabsWidth: Float, height: Float, inset: Float): TabsFold {
    val gone = smoothstep(FacesFadeStart, FacesFadeEnd, progress)
    return tabsFold(progress, tabsWidth, height, inset, scalesFaces = false, facesAlpha = 1f - gone, facesBlur = gone)
}

/**
 * Returns where a bar [progress] of the way to minimized starts in a room [width] wide: centred while it rests, at the
 * room's start once minimized, as Apple's tab bar moves its minimized circle to the start of a tablet's window.
 *
 * @param progress How far the bar has minimized, from 0 to 1, past either while its spring overshoots.
 * @param width The width of the room the bar stands in.
 * @param barWidth The width of the resting bar.
 * @return The distance of the bar's start from the room's, in pixels.
 */
internal fun minimizedBarStart(progress: Float, width: Float, barWidth: Float): Float =
    lerp(max(0f, (width - barWidth) / 2f), 0f, progress.coerceIn(0f, 1f))

/**
 * Decides when a [QuvenGlassMinimizingBar] minimizes from the scrolling of the content under it, as Apple's tab bar does
 * when it minimizes on scrolling down: once the content has scrolled down [threshold] pixels on end the bar minimizes,
 * and it grows back when the content has scrolled back to where it stood, is drawn or flung against its top, or when
 * [expand] is called. A nested scroll reports no offset, so where the content stands is the distance scrolled since
 * the minimizer was made or last [reset]. Hand [nestedScrollConnection] to the scrolling content's `nestedScroll`
 * modifier.
 *
 * @param threshold How far, in pixels, the content scrolls down on end before the bar minimizes.
 */
@Stable
public class QuvenGlassBarMinimizer(private val threshold: Float) {

    private var travel by mutableFloatStateOf(0f)
    private var position = 0f
    private var isDrawn by mutableStateOf(false)

    /** Gets whether the bar stands minimized. */
    public var minimized: Boolean by mutableStateOf(false)
        private set

    /** Gets how far the scrolling under way has drawn the resting bar towards minimizing, from 0 to 1. */
    public val leaning: Float
        get() = if (minimized || !isDrawn) 0f else ((travel / threshold - LeanFrom) / (1f - LeanFrom)).coerceIn(0f, 1f)

    /** Expands the bar, as a press on the minimized bar does. */
    public fun expand() {
        minimized = false
        travel = 0f
    }

    /** Expands the bar and clears the distance scrolled, for content that starts again at its top. */
    public fun reset() {
        expand()
        position = 0f
    }

    /** Gets the connection that follows the content's scrolling. */
    public val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            position = max(0f, position - consumed.y)
            isDrawn = true
            when {
                consumed.y < 0f -> {
                    travel -= consumed.y
                    if (travel >= threshold) minimized = true
                }
                consumed.y > 0f -> travel = 0f
            }
            if (available.y > 0f || (minimized && position <= 0f)) expand()
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            isDrawn = false
            if (available.y > 0f) expand()
            return Velocity.Zero
        }
    }
}

/**
 * Returns a [QuvenGlassBarMinimizer] that minimizes the bar once the content has scrolled down a little, as Apple's does.
 *
 * @return The minimizer.
 */
@Composable
public fun rememberQuvenGlassBarMinimizer(): QuvenGlassBarMinimizer {
    val threshold = with(LocalDensity.current) { MinimizeTravel.toPx() }
    return remember(threshold) { QuvenGlassBarMinimizer(threshold) }
}

private val MinimizeTravel = 58.dp

// The share of the way that leaves the bar as it is.
private const val LeanFrom = 0.22f
private const val FacesFadeStart = 0.2f
private const val FacesFadeEnd = 0.7f
