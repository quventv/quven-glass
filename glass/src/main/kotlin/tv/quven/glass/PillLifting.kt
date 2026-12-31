package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlinx.coroutines.flow.collectLatest

/**
 * How the pill of a [QuvenGlassSegmentedTrack] lifts under a press or on its way to another option: within the track's
 * own glass, into a lens of clear glass over the track, as Apple's tab bar lifts its selection, or not at all.
 */
internal sealed interface PillLifting {

    /**
     * Returns what the track's glass reads of the pill.
     *
     * @param motion The pill's motion.
     * @param frame Where the pill stands at this frame.
     * @param rect The pill's rectangle in the track, swollen by its press.
     * @param radius The radius of the pill's corners.
     * @return The pill the glass draws.
     */
    fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill

    /**
     * Returns how far the track's own glass is lifted, which grows and lights it.
     *
     * @param motion The pill's motion.
     * @return The lift.
     */
    fun trackLift(motion: GlassPillMotion): Float = motion.press.value

    /**
     * Returns where the pill stands at this frame, as far as it has lifted, which is where the options take their held look.
     *
     * @param motion The pill's motion.
     * @param optionSize The size every option takes.
     * @param density The density the frame is measured at.
     * @return The bounds, in pixels from the first option's start.
     */
    fun body(motion: GlassPillMotion, optionSize: DpSize, density: Density): Rect = motion.frame(optionSize, density).rect

    /**
     * Returns how many times larger the option under the pill stands: its own size, for a pill that does not magnify.
     *
     * @return The scale.
     */
    fun magnification(): Float = 1f

    /**
     * Returns the modifier of the track, its glass and its options together.
     *
     * @param grounds What the track stands over, the furthest first.
     * @return The modifier.
     */
    fun track(grounds: List<GlassGround>): Modifier = Modifier

    /**
     * Draws what stands over the track while the pill is lifted: nothing, for a pill that stays in the track's glass.
     *
     * @param motion The pill's motion.
     * @param optionSize The size every option takes.
     * @param growth How the track has grown, which carries what stands over it.
     */
    @Composable
    fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize, growth: TrackGrowth) = Unit

    /** The pill lifts within the track's glass: it bends what lies under it and swells the glass where it stands. */
    data object WithinGlass : PillLifting {

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val lift = motion.lift.coerceAtLeast(0f)
            return GlassPill(rect, radius, motion.alpha.value, pillLens(frame.right - frame.left, frame.restWidth, lift), lift)
        }
    }

    /** The pill never lifts: it slides as a platter and the track's glass holds still under a press. */
    data object Flat : PillLifting {

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill =
            GlassPill(rect, radius, motion.alpha.value, lens = 0f, lift = 0f)

        override fun trackLift(motion: GlassPillMotion): Float = 0f
    }

    /**
     * The pill lifts into a lens of clear glass taller than the track, which stands over the page and the track's glass and bends them
     * together; the option it holds stands over it, larger and as sharp as at rest. The platter travels with it and fades as it rises, so
     * the lens is clear once lifted and dark again as it settles.
     */
    class IntoLens : PillLifting {

        private val lens = LensLift(LensMotion.TabBar)
        private val together = QuvenGlassBackdrop()

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val body = lensAbout(rect.center, Size(frame.restWidth, frame.restHeight), LensGrowth.inPixels(frame.density), lens.value)
            return GlassPill(body, radius * body.height / rect.height, motion.alpha.value * platterUnder(lens.value), lens = 0f, lift = 0f)
        }

        override fun body(motion: GlassPillMotion, optionSize: DpSize, density: Density): Rect {
            val pill = motion.frame(optionSize, density)
            return lensAbout(pill.rect.center, Size(pill.restWidth, pill.restHeight), LensGrowth.inPixels(pill.density), lens.value)
        }

        override fun magnification(): Float = 1f + LensMagnifies * lens.value

        override fun track(grounds: List<GlassGround>): Modifier = Modifier.quvenGlassSource(together, grounds)

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize, growth: TrackGrowth) {
            LaunchedEffect(motion) {
                snapshotFlow { motion.press.targetValue > 0f || motion.isCrossing }.collectLatest { lens.follow(it) }
            }
            val shown by remember { derivedStateOf { lens.value > 0f } }
            if (!shown) return
            // The lens stands over the track, apart from any container its glass would otherwise join.
            CompositionLocalProvider(LocalGlassContainer provides null) {
                val frame: Density.() -> Rect = { growth.carried(body(motion, optionSize, this), this) }
                Box(
                    Modifier
                        .matchParentSize()
                        .standingAt(frame)
                        .graphicsLayer { alpha = smoothstep(0f, LensShown, lens.value) }
                        .lensGlass(together, TabLensMaterial, frame),
                )
            }
        }
    }
}

/**
 * Returns the bounds of a tab bar's lens: its pill grown as it lifts, and squeezed, as much taller as it is
 * narrower, while it swings past its rest.
 *
 * @param centre The pill's middle.
 * @param rest The pill's size at rest.
 * @param growth How much wider and taller than the pill the lifted lens stands, in pixels.
 * @param lift How far it has lifted, from 0 to 1, below 0 past its rest.
 * @return The bounds.
 */
internal fun lensAbout(centre: Offset, rest: Size, growth: Size, lift: Float): Rect {
    val width = rest.width + growth.width * lift
    val height = if (lift >= 0f) rest.height + growth.height * lift else rest.height * rest.width / width
    val half = Offset(width / 2f, height / 2f)
    return Rect(centre - half, centre + half)
}

/**
 * Returns how much of the platter shows under a tab bar's lens: it stays until the lens has all but lifted.
 *
 * @param lift How far the lens has lifted.
 * @return The opacity, from 0 to 1.
 */
internal fun platterUnder(lift: Float): Float = 1f - lift.coerceIn(0f, 1f).pow(5)

/** How much larger the lens is than the pill it lifts from, before the track grows it, as read on an iPhone with iOS 27. */
private val LensGrowth = DpSize(16.9.dp, 15.95.dp)

/** How much larger the option a lens holds stands once lifted, as a share of its size: 1.2 times in all, with the track's own growth. */
private const val LensMagnifies = 0.158f

/** The share of the lift by which the lens has fully appeared. */
private const val LensShown = 0.3f

/** The glass of a tab bar's lens: it gathers what lies about it, parted into colours. */
private val TabLensMaterial: QuvenGlassStyle = GlassLensThumb.LensMaterial.copy(
    rim = GlassLensThumb.LensMaterial.rim.copy(shines = 0.57f, rings = 0.32f),
    lens = GlassLensThumb.heldEdge(fold = 15.4.dp, gathers = true).copy(bevel = 7.37.dp, parting = 6.34.dp, partingWidth = 14.2.dp, outset = 0.09.dp),
)

private fun DpSize.inPixels(density: Float): Size = Size(width.value * density, height.value * density)
