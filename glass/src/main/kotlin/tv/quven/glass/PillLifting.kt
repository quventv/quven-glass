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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch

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
     * @return The outline, in pixels from the first option's start.
     */
    fun body(motion: GlassPillMotion, optionHeight: Dp, density: Density): RoundRect =
        motion.frame(optionHeight, density).rect.let { RoundRect(it, CornerRadius(it.height / 2f)) }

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
        private val drop = LensDrop(LensGive.TabBar)
        private val together = QuvenGlassBackdrop()

        override fun pill(motion: GlassPillMotion, frame: PillFrame, rect: Rect, radius: Float): GlassPill {
            val body = lens(frame, rect.center)
            return GlassPill(body.boundingRect, radius * body.topLeftCornerRadius.y * 2f / rect.height, motion.alpha.value * lens.platter, lens = 0f, lift = 0f)
        }

        override fun body(motion: GlassPillMotion, optionHeight: Dp, density: Density): RoundRect {
            val pill = motion.frame(optionHeight, density)
            return lens(pill, pill.rect.center)
        }

        private fun lens(pill: PillFrame, centre: Offset): RoundRect {
            val size = grownLens(Size(pill.restWidth, pill.restHeight), LensGrowth.inPixels(pill.density), lens.growth, drop.stretch)
            return lensOutline(centre + Offset(drop.shift * size.width, 0f), size, drop.stretch)
        }

        override fun magnification(): Float = 1f + look.magnifies * lens.value

        override fun track(grounds: List<GlassGround>): Modifier = Modifier.quvenGlassSource(together, grounds)

        @Composable
        override fun BoxScope.Lens(motion: GlassPillMotion, optionHeight: Dp, growth: TrackGrowth) {
            LaunchedEffect(motion) {
                launch { drop.follow(isStiff = { motion.isCrossing && lens.value < LensStands }) { motion.travelled } }
                lens.follow(motion.finger) { motion.finger.isDown || motion.isCrossing }
            }
            val shown by remember { derivedStateOf { lens.value > 0f } }
            if (!shown) return
            // The lens joins no container's glass.
            CompositionLocalProvider(LocalGlassContainer provides null) {
                val frame: Density.() -> RoundRect = { growth.carried(body(motion, optionHeight, this), this) }
                Box(
                    Modifier
                        .matchParentSize()
                        .standingAt { frame().boundingRect }
                        .graphicsLayer { alpha = smoothstep(LensShows, LensShown, lens.value) }
                        .lensGlass(together, look.material, frame),
                )
            }
        }
    }
}

/**
 * Returns the size of a tab bar's lens before its movement draws it out: that of its pill and its growth, the less of it the longer it is drawn.
 *
 * @param rest The pill's size at rest.
 * @param growth How much wider and taller than the pill the lens stands at rest, in pixels.
 * @param grown How much of that it has grown, from 0 to 1.
 * @param stretch How many times longer its movement makes it.
 * @return The size.
 */
internal fun grownLens(rest: Size, growth: Size, grown: Float, stretch: Float): Size {
    val kept = grown * (1f - GrowthSpent * (stretch - 1f).coerceAtLeast(0f))
    return Size(rest.width + growth.width * kept, rest.height + growth.height * kept)
}

/** The growth of the lens over the pill it lifts from. */
private val LensGrowth = DpSize(16.dp, 16.dp)

/** The share of its growth a lens loses for each time its length it is drawn out by. */
private const val GrowthSpent = 1.75f

/** The share of the lift from which the body of a crossing lens is thrown about. */
private const val LensStands = 0.96f

/** The shares of the lift between which the edge of the lens appears. */
private const val LensShows = 0.2f
private const val LensShown = 0.8f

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
