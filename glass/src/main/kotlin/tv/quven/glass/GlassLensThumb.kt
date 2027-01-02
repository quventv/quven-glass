package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp

/**
 * The thumb of a control that lifts into a lens of glass while it is held, as the thumbs of Apple's switches and sliders
 * do: a white capsule that blurs away into clear glass, larger than itself, which shows what lies under it at its own size
 * and bends it near its rim.
 *
 * @property thumb The size of the thumb at rest.
 * @property lens The size of the lens it lifts into.
 * @property colour The colour of the thumb at rest.
 * @property shadow The soft shadow the thumb casts at rest, which fades with it, or `null` for none.
 * @property glass The clear glass of the lens once lifted.
 * @property frost How far the lens blurs what it shows while the thumb turns into it.
 * @property gathering How much further a lens about to settle gathers what lies about it than one that stands.
 * @property give How the lens gives as it moves.
 */
internal class GlassLensThumb(
    val thumb: DpSize,
    val lens: DpSize,
    val colour: Color = Color.White,
    val shadow: Shadow? = null,
    val glass: QuvenGlassStyle = LensMaterial,
    val frost: Dp = LensFrost,
    val gathering: Dp = 0.dp,
    val give: LensGive = LensGive.Control,
) {

    /**
     * Returns the thumb's outline, centred on [centre], [lift] of the way into the lens: it grows as it blurs away.
     *
     * @param density The density the frame is measured in.
     * @param centre The thumb's centre, in pixels.
     * @param lift How far the thumb has lifted into the lens, from 0 to 1.
     * @param stretch How many times longer than at rest its movement makes the lens.
     * @return The outline, in pixels.
     */
    fun frame(density: Density, centre: Offset, lift: Float, stretch: Float = 1f): RoundRect {
        val longer = lerp(1f, stretch, lift.coerceIn(0f, 1f))
        return lensOutline(centre, with(density) { lerp(thumb, lens, lift).toSize() }, longer)
    }

    /**
     * Returns the material of the lens [lift] of the way into it: frosted while the thumb blurs into it, clear once it
     * has lifted, and gathering the more of what lies about it the less it has. Its edge, its shadow and the light on its rim come and go with
     * it, so nothing of the lens is left to vanish at once when the thumb settles.
     *
     * @param lift How far the thumb has lifted into the lens, from 0 to 1.
     * @return The material.
     */
    fun material(lift: Float): QuvenGlassStyle {
        val shown = smoothstep(0f, ThumbGone, lift)
        val bends = smoothstep(EdgeShows, EdgeShown, lift)
        val gathered = gathering * (1f - lift.coerceIn(0f, 1f))
        return glass.withBlur(lerp(frost, 0.dp, smoothstep(FrostClearStart, 1f, lift))).copy(
            shadow = glass.shadow.copy(alpha = glass.shadow.alpha * shown),
            specular = glass.specular * shown,
            rimShade = glass.rimShade * smoothstep(ShadeComes, 1f, lift),
            lens = with(glass.lens) { copy(reach = reach * bends, spread = (spread + gathered) * bends, parting = parting * bends) },
        )
    }

    /**
     * Returns how far the thumb is blurred [lift] of the way into the lens: crisp at rest, blurring as it fades.
     *
     * @param lift How far the thumb has lifted into the lens, from 0 to 1.
     * @return The blur radius.
     */
    fun thumbBlur(lift: Float): Dp = ThumbFrost * smoothstep(0f, ThumbGone, lift)

    companion object {
        /** The blur of the track under the lens as the thumb turns into it. */
        val LensFrost: Dp = 4.dp

        /** The shadow of a slider's thumb at rest. */
        val RestingShadow: Shadow = Shadow(radius = 8.dp, color = Color.Black, offset = DpOffset(0.dp, 2.dp), alpha = 0.12f)

        /** The blur of the thumb as it fades into the lens. */
        val ThumbFrost: Dp = 5.dp

        /** The share of the lift by which the thumb has gone. */
        const val ThumbGone: Float = 0.9f

        // The share of the lift from which the lens begins to shade.
        private const val ShadeComes = 0.35f

        // The shares of the lift between which the edge comes to bend.
        private const val EdgeShows = 0.15f
        private const val EdgeShown = 0.35f

        /** The share of the lift from which the lens begins to clear. */
        const val FrostClearStart: Float = 0.3f

        /**
         * Returns the edge of a held lens, whatever its size: a narrow fold at the rim and, in a lens that gathers what lies about it, a spread
         * towards its middle, the same in all of them.
         *
         * @param fold How far in the rim shows.
         * @param gathers Whether the lens gathers what lies about it.
         * @return The edge.
         */
        fun heldEdge(fold: Dp, gathers: Boolean): QuvenGlassLens =
            QuvenGlassLens(bevel = 6.6.dp, bevelShare = 1f, reach = fold, reachShare = 1f, spread = if (gathers) 5.47.dp else 0.dp, spreadWidth = 30.9.dp)

        // The veil over what the lens of a switch or slider shows.
        private val ThumbTone = QuvenGlassTone(lift = 0.1f, depth = 0f, gain = 0.9f, saturation = 1f)

        /** The clear glass of a held lens, which every control's is made from. */
        val LensMaterial: QuvenGlassStyle = QuvenGlassStyle.Clear.copy(
            backdropScale = 1f,
            brighten = 0f,
            // The light of a held lens, and of clear glass.
            specular = QuvenGlassStyle.Standard.specular,
            rim = QuvenGlassRim.Frosted.copy(mirrors = 0f, bites = 0f, rings = 0.65f),
            shadow = Color.Transparent,
            rimShade = 0.05f,
        ).withTone(QuvenGlassTone.None).withFrost(QuvenGlassFrost.None)

        private val ThumbSize = DpSize(37.dp, 24.dp)
        private val ThumbMaterial = LensMaterial.withTone(ThumbTone).copy(rimShade = 0.23f)

        /** Gets the thumb of a slider and the lens it lifts into, which shows its track where it lies. */
        val Slider: GlassLensThumb =
            GlassLensThumb(ThumbSize, DpSize(57.6.dp, 37.3.dp), shadow = RestingShadow, glass = ThumbMaterial.copy(lens = heldEdge(fold = 10.7.dp, gathers = false)))

        /** Gets the thumb of a switch and the lens it lifts into, which gathers its track about it. */
        val Switch: GlassLensThumb =
            GlassLensThumb(ThumbSize, DpSize(58.2.dp, 38.5.dp), glass = ThumbMaterial.copy(lens = heldEdge(fold = 14.75.dp, gathers = true)), gathering = 15.dp)
    }
}

/**
 * Records this node's content into [backdrop], which a lens bends, over what [grounds] hold, and draws it with a hole where the lens [frame]
 * reads stands, so the lens alone shows the content there; as the lens fades, the content fades back into the hole.
 *
 * @param backdrop The backdrop the content records into, see-through so the lens shows what lies under the content where it cannot be recorded.
 * @param grounds What the content is drawn over, the furthest first.
 * @param opacity Reads how much of the lens shows, from 0 to 1.
 * @param frame Reads the lens's outline in this node's coordinates, or `null` while no lens stands over it.
 * @return The decorated modifier.
 */
internal fun Modifier.lensSource(
    backdrop: QuvenGlassBackdrop,
    grounds: List<GlassGround> = emptyList(),
    opacity: () -> Float = { 1f },
    frame: Density.() -> RoundRect?,
): Modifier = outlineHole(opacity, frame).quvenGlassSource(backdrop, grounds)

/**
 * Draws a lens of [material] over [backdrop], which the content it bends records into through [lensSource]. A lens magnifies what it
 * bends, so a third of a pixel out of place would show in every colour of its rim: it stands at [frame] exactly.
 *
 * @param backdrop The backdrop the content records into.
 * @param material The lens's glass.
 * @param frame Reads the outline whose bounds this node is [standingAt].
 * @return The decorated modifier.
 */
internal fun Modifier.lensGlass(backdrop: QuvenGlassBackdrop, material: QuvenGlassStyle, frame: Density.() -> RoundRect): Modifier =
    liquidGlass(backdrop, material, StandingOutline(frame), adapts = false)

/**
 * Draws a control's track with a [GlassLensThumb] over it: the track records into a backdrop of its own, together with the page it stands on
 * where the control lies outside the page's source, which the lens bends, and shows through a hole where the lens stands; the thumb blurs
 * away into the lens as it lifts.
 *
 * @param thumb The thumb's sizes and materials.
 * @param lens How far the thumb has lifted into the lens.
 * @param centre Reads the thumb's centre, in pixels, in the parent's coordinates, given the parent's size.
 * @param liquid Whether the lens is drawn: without Liquid Glass the thumb stays its thumb.
 * @param isStiff Reads whether the lens's body still goes along with it, as [LensDrop.follow] has it.
 * @param content Lays out what stands over the thumb and its lens, such as a control's options, which the lens leaves as they are.
 * @param track Draws the track over the parent's bounds.
 */
@Composable
internal fun BoxScope.LensTrack(
    thumb: GlassLensThumb,
    lens: LensLift,
    centre: Density.(size: IntSize) -> Offset,
    liquid: Boolean,
    isStiff: () -> Boolean = { false },
    content: @Composable BoxScope.() -> Unit = {},
    track: DrawScope.() -> Unit,
) {
    val density = LocalDensity.current
    val backdrop = remember { QuvenGlassBackdrop(seeThrough = true) }
    val grounds = rememberGrounds(LocalQuvenGlassBackdrop.current)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val drop = remember(thumb.give) { LensDrop(thumb.give) }
    val place by rememberUpdatedState(centre)
    val stiff by rememberUpdatedState(isStiff)
    LaunchedEffect(drop, density, liquid) {
        if (liquid) drop.follow(isStiff = { stiff() }) { with(density) { place(size).x.toDp().value } }
    }
    val frame: () -> RoundRect = { thumb.frame(density, density.centre(size), lens.growth, drop.stretch) }
    Box(
        Modifier
            .matchParentSize()
            .onSizeChanged { size = it }
            .then(if (liquid) Modifier.lensSource(backdrop, grounds) { frame().takeIf { lens.value > 0f } } else Modifier)
            .drawBehind(track),
    )
    LensThumb(thumb, backdrop, lens, frame, liquid)
    Box(Modifier.matchParentSize(), content = content)
}

/**
 * Draws a [GlassLensThumb] at the frame [frame] reads, over [backdrop], which records the track.
 *
 * @param thumb The thumb's sizes and materials.
 * @param backdrop The backdrop the track records into.
 * @param lens How far the thumb has lifted into the lens.
 * @param frame Reads the thumb's frame in the parent's coordinates, given its lift.
 * @param liquid Whether the lens is drawn: without Liquid Glass the thumb stays its thumb as it grows.
 */
@Composable
private fun BoxScope.LensThumb(
    thumb: GlassLensThumb,
    backdrop: QuvenGlassBackdrop,
    lens: LensLift,
    frame: () -> RoundRect,
    liquid: Boolean,
) {
    val lifted = lens.value
    val glass = if (liquid && lifted > 0f) Modifier.lensGlass(backdrop, remember(lifted) { thumb.material(lifted) }) { frame() } else Modifier
    Box(
        Modifier
            .matchParentSize()
            .standingAt { frame().boundingRect }
            .testTag(LensThumbTag)
            .then(glass),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (liquid) lens.platter else 1f }
                .blur(if (liquid) thumb.thumbBlur(lifted) else 0.dp, BlurredEdgeTreatment.Unbounded)
                .then(thumb.shadow?.let { Modifier.dropShadow(CircleShape, it) } ?: Modifier)
                .background(thumb.colour, CircleShape),
        )
    }
}

/** The test tag of the thumb a [LensTrack] draws. */
internal const val LensThumbTag = "quven-glass-lens-thumb"
