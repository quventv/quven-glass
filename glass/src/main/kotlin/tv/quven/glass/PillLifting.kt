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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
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
     * Returns the modifier of the track, its glass and its options together.
     *
     * @param grounds What the track stands over, the furthest first.
     * @return The modifier.
     */
    fun track(grounds: List<GlassGround>): Modifier = Modifier

    /**
     * Draws what stands over the track while the pill is lifted.
     *
     * @param motion The pill's motion.
     * @param optionSize The size every option takes.
     */
    @Composable
    fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize)

    /** The pill lifts within the track's glass: it bends what lies under it and swells the glass where it stands. */
    data object WithinGlass : PillLifting {

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val lift = motion.lift.coerceAtLeast(0f)
            return GlassPill(rect, radius, motion.alpha.value, pillLens(frame.right - frame.left, frame.restWidth, lift), lift)
        }

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize) = Unit
    }

    /** The pill never lifts: it slides as a platter and the track's glass holds still under a press. */
    data object Flat : PillLifting {

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill =
            GlassPill(rect, radius, motion.alpha.value, lens = 0f, lift = 0f)

        override fun trackLift(motion: GlassPillMotion): Float = 0f

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize) = Unit
    }

    /**
     * The pill lifts into a lens of clear glass taller than the track, which stands over the page, the track's glass and its options
     * together. The platter travels with it and fades as it rises, so the lens is clear once lifted and dark again as it settles.
     */
    class IntoLens : PillLifting {

        private val lens = LensLift(LensMotion.TabBar)
        private val together = QuvenGlassBackdrop()

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val body = lensAbout(rect.center, Size(frame.restWidth, frame.restHeight), lens.value)
            return GlassPill(body, radius * body.height / rect.height, motion.alpha.value * platterUnder(lens.value), lens = 0f, lift = 0f)
        }

        override fun body(motion: GlassPillMotion, optionSize: DpSize, density: Density): Rect {
            val pill = motion.frame(optionSize, density)
            return lensAbout(pill.rect.center, Size(pill.restWidth, pill.restHeight), lens.value)
        }

        override fun track(grounds: List<GlassGround>): Modifier = Modifier.quvenGlassSource(together, grounds)

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionSize: DpSize) {
            LaunchedEffect(motion) {
                snapshotFlow { motion.press.targetValue > 0f || motion.isCrossing }.collectLatest { lens.follow(it) }
            }
            val shown by remember { derivedStateOf { lens.value > 0f } }
            if (!shown) return
            // The lens stands over the track, apart from any container its glass would otherwise join.
            CompositionLocalProvider(LocalGlassContainer provides null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .standingAt { body(motion, optionSize, this) }
                        .graphicsLayer { alpha = smoothstep(0f, LensShown, lens.value) }
                        .lensGlass(together, LensMaterial),
                )
            }
        }
    }
}

/**
 * Returns the bounds of a tab bar's lens: its pill grown in proportion as it lifts, and squeezed, as much taller as it is narrower,
 * while it swings past its rest.
 *
 * @param centre The pill's middle.
 * @param rest The pill's size at rest.
 * @param lift How far it has lifted, from 0 to 1, below 0 past its rest.
 * @return The bounds.
 */
internal fun lensAbout(centre: Offset, rest: Size, lift: Float): Rect {
    val across = 1f + LensGrowth * lift
    val down = if (lift >= 0f) across else 1f / across
    val half = Offset(rest.width * across / 2f, rest.height * down / 2f)
    return Rect(centre - half, centre + half)
}

/**
 * Returns how much of the platter shows under a tab bar's lens: it stays until the lens has all but lifted.
 *
 * @param lift How far the lens has lifted.
 * @return The opacity, from 0 to 1.
 */
internal fun platterUnder(lift: Float): Float = 1f - lift.coerceIn(0f, 1f).pow(5)

/** How much larger the lens is than the pill it lifts from, as read on an iPhone with iOS 27. */
private const val LensGrowth = 0.195f

/** The share of the lift by which the lens has fully appeared. */
private const val LensShown = 0.3f

/** The glass of a tab bar's lens: it shows the entries a little larger, and at its rim, parted into colours, what lies beyond it. */
private val LensMaterial: QuvenGlassStyle = GlassLensThumb.LensMaterial.copy(
    thinTone = QuvenGlassTone.None,
    thickTone = QuvenGlassTone.None,
    largeTone = QuvenGlassTone.None,
    lightTone = QuvenGlassTone.None,
    brighten = 0f,
    zoom = 0.93f,
    lens = QuvenGlassLens(bevelShare = 0.31f, reachShare = -0.14f),
    specular = 0.8f,
    dispersion = 0.15f,
    shadow = Color.Transparent,
)
