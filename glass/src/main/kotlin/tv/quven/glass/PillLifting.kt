package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** Defines how the pill of a [QuvenGlassSegmentedTrack] lifts under a press or between two options. */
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
     * @param optionHeight The height of an option.
     * @param density The density the frame is measured at.
     * @return The bounds, in pixels from the first option's start.
     */
    fun body(motion: GlassPillMotion, optionHeight: Dp, density: Density): Rect = motion.frame(optionHeight, density).rect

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
     * @param optionHeight The height of an option.
     * @param growth How the track has grown, which carries what stands over it.
     */
    @Composable
    fun BoxScope.Lens(motion: GlassPillMotion, optionHeight: Dp, growth: TrackGrowth) = Unit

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
     * together; the option it holds stands over it, as large as the look asks, enlarged as a picture. The platter travels with it
     * and fades as it rises, so the lens is clear once lifted and dark again as it settles.
     *
     * @param look The lens.
     */
    class IntoLens(private val look: TabLens) : PillLifting {

        private val lens = LensLift(LensMotion.TabBar)
        private val together = QuvenGlassBackdrop()

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val body = lens(motion, frame, rect.center)
            return GlassPill(body, radius * body.height / rect.height, motion.alpha.value * platterUnder(lens.value), lens = 0f, lift = 0f)
        }

        override fun body(motion: GlassPillMotion, optionHeight: Dp, density: Density): Rect {
            val pill = motion.frame(optionHeight, density)
            return lens(motion, pill, pill.rect.center)
        }

        // On its way a lens has half its height.
        private fun lens(motion: GlassPillMotion, pill: PillFrame, centre: Offset): Rect {
            val growth = LensGrowth.inPixels(pill.density)
            val height = growth.height * smoothstep(PlatterGone, LensWhole, lens.value) * (1f + motion.nearness) / 2f
            return lensAbout(centre, Size(pill.restWidth, pill.restHeight), growth.copy(height = height), lens.value)
        }

        override fun magnification(): Float = 1f + look.magnifies * lens.value

        override fun track(grounds: List<GlassGround>): Modifier = Modifier.quvenGlassSource(together, grounds)

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionHeight: Dp, growth: TrackGrowth) {
            LaunchedEffect(motion) {
                lens.follow(motion.finger) { motion.finger.isDown || motion.isCrossing }
            }
            val shown by remember { derivedStateOf { lens.value > 0f } }
            if (!shown) return
            // The lens joins no container's glass.
            CompositionLocalProvider(LocalGlassContainer provides null) {
                val frame: Density.() -> Rect = { growth.carried(body(motion, optionHeight, this), this) }
                Box(
                    Modifier
                        .matchParentSize()
                        .standingAt(frame)
                        .graphicsLayer { alpha = smoothstep(0f, LensShown, lens.value) }
                        .lensGlass(together, look.material, frame),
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
 * Returns how much of the platter shows under a tab bar's lens: it stays until the lens has all but lifted, and goes at once.
 *
 * @param lift How far the lens has lifted.
 * @return The opacity, from 0 to 1.
 */
internal fun platterUnder(lift: Float): Float = 1f - smoothstep(PlatterStays, PlatterGone, lift)

/** The growth of the lens over the pill it lifts from. */
private val LensGrowth = DpSize(16.dp, 16.dp)

/** The shares of the lift between which the platter goes. */
private const val PlatterStays = 0.66f
private const val PlatterGone = 0.79f

/** The share of the lift by which the lens has its whole height. */
private const val LensWhole = 0.95f

/** The share of the lift by which the lens has fully appeared. */
private const val LensShown = 0.3f

/**
 * The lens the pill of a tab bar lifts into.
 *
 * @property magnifies How much larger the option it holds stands once lifted, as a share of its size and beside the track's own growth.
 * @property material Its glass, which gathers what lies about it, parted into colours.
 */
internal class TabLens(val magnifies: Float, val material: QuvenGlassStyle) {
    companion object {
        /** The scale of the tab under the lens of a phone's bar. */
        private const val PhoneMagnifies = 0.158f

        // The edge of the lens over a bar 44 pt tall.
        private val LowEdge =
            GlassLensThumb.heldEdge(fold = 8.3.dp, gathers = true).copy(bevel = 4.64.dp, parting = 4.8.dp, partingWidth = 9.9.dp, outset = 0.09.dp, partingSides = 1.45.dp)

        private fun glass(shines: Float, edge: QuvenGlassLens): QuvenGlassStyle =
            GlassLensThumb.LensMaterial.copy(rim = GlassLensThumb.LensMaterial.rim.copy(shines = shines), lens = edge)

        /** Gets the lens of a phone's bar. */
        val Phone: TabLens = TabLens(
            magnifies = PhoneMagnifies,
            glass(shines = 0.57f, GlassLensThumb.heldEdge(fold = 15.4.dp, gathers = true).copy(bevel = 7.37.dp, parting = 6.37.dp, partingWidth = 13.8.dp, outset = 0.09.dp)),
        )

        /** Gets the lens of the bar at the top of a tablet's window, which leaves the words at their size. */
        val Tablet: TabLens = TabLens(
            magnifies = 0f,
            glass(shines = 1.18f, LowEdge),
        )

        /** Gets the lens of a phone's bar with the phone on its side. */
        val PhoneOnItsSide: TabLens = TabLens(magnifies = PhoneMagnifies, glass(shines = 0.85f, LowEdge))
    }
}

private fun DpSize.inPixels(density: Float): Size = Size(width.value * density, height.value * density)
