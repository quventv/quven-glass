package tv.quven.glass

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlin.coroutines.coroutineContext

/**
 * Represents the pose of the glass between a control and the panel it turns into. The first four are shares of the way from the
 * control's bounds to the panel's, past either end where the body swings past it.
 *
 * @property x How far the body's middle has gone across.
 * @property y How far its middle has gone down or up.
 * @property width How far its width has grown.
 * @property height How far its height has grown.
 * @property round How round the body is: 1 for a capsule, 0 for the panel's corners.
 * @property swell How much larger than the control the body stands, as a pressed control does.
 * @property glass How much of its blur the panel's glass shows.
 * @property tone How much of its tone it shows, which leaves before the blur as a panel closes and comes after it as one opens.
 * @property dull How much of its own blur and its bend it shows, in place of the sharp page of thin glass.
 * @property face How much of the control's own face shows.
 * @property content How much of the panel's content shows, which is blurred the less the more of it does.
 * @property zoom How much larger the content stands than the body does, each as a share of its open size.
 * @property rides How far the content strays from the body's middle, as a share of how far the panel's own lies from a point near its top, so
 * that a short panel's content rides up and a tall one's down.
 * @property even How far the body's height leans towards its width, which keeps a body that grows nearly as round as a drop.
 * @property fall How far the edge next to the control hangs off its place, as a share of the panel's height.
 * @property disc How much of the control's own glass shows apart from the body's: it stays on its corner as the body leaves, and stands
 * beside it before the body is gone.
 * @property bend How much the control's own glass bends the page, as it does whole until its body leaves.
 * @property past How far the control's own glass stands past its place as it lands, away from the panel.
 * @property join The distance below which the body and the control's own glass flow together, as one drop.
 * @property bare How much of the page shows unblurred through the glass.
 * @property yields How far bright details of the page give way under the glass, as a share of what they do under the panel at rest.
 * @property warp How far in the rim shows the content, which the glass's edge bends as it does the page, until the content has come into focus.
 */
internal data class MorphPose(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val round: Float,
    val swell: Dp = 0.dp,
    val glass: Float = 1f,
    val tone: Float = 1f,
    val dull: Float = 1f,
    val face: Float = 0f,
    val content: Float = 0f,
    val zoom: Float = 1f,
    val rides: Float = 0f,
    val even: Float = 0f,
    val fall: Float = 0f,
    val disc: Float = 0f,
    val bend: Float = 1f,
    val past: Dp = 0.dp,
    val join: Dp = 56.dp,
    val bare: Float = 0f,
    val yields: Float = 1f,
    val warp: Dp = 0.dp,
) {

    /** Gets how much of the glass's edge shows, which goes last. */
    val edge: Float
        get() = (glass / EdgeLeaves).coerceAtMost(1f)

    /**
     * Returns a value indicating whether the body takes the control's own glass along, flattened, rather than leaves it standing. It leaves a
     * control it comes out of a part of.
     *
     * @param isPart Whether the body comes out of a part of the control.
     * @return `true` if it takes the glass along.
     */
    fun carriesDisc(isPart: Boolean): Boolean = bend < 1f && !isPart

    /**
     * Returns how much of the control's own glass shows over the body's. The glass of a control the body comes out of a part of is one drop
     * with it, and stands by itself only as far as the body is gone.
     *
     * @param isPart Whether the body comes out of a part of the control.
     * @return The share, from 0 to 1.
     */
    fun discShows(isPart: Boolean): Float = if (isPart) 1f - glass else disc

    /** Gets how much of the page a panel without liquid glass hides, as one that fades. */
    val opacity: Float
        get() = (glass + tone) / 2f

    /**
     * Returns this pose moved by [share] of [away], as a body turned back on its way is.
     *
     * @param away The pose to lean towards, as a difference from rest.
     * @param share How much of it is left, from 0 to 1.
     * @return The pose.
     */
    fun leaning(away: MorphPose, share: Float): MorphPose =
        if (share <= 0f) this else combinedWith(away) { mine, its -> mine + its * share }.withinItsShares()

    /**
     * Returns what this pose is ahead of [other].
     *
     * @param other The pose to measure from.
     * @return The difference, property by property.
     */
    fun since(other: MorphPose): MorphPose = combinedWith(other) { mine, its -> mine - its }

    /**
     * Returns the pose [fraction] of the way from this one to [next].
     *
     * @param next The pose at 1.
     * @param fraction How far along, from 0 to 1.
     * @return The pose between.
     */
    fun towards(next: MorphPose, fraction: Float): MorphPose = combinedWith(next) { mine, its -> lerp(mine, its, fraction) }

    // The one list of the properties: each of them, from both poses.
    private inline fun combinedWith(other: MorphPose, of: (mine: Float, its: Float) -> Float): MorphPose = MorphPose(
        x = of(x, other.x),
        y = of(y, other.y),
        width = of(width, other.width),
        height = of(height, other.height),
        round = of(round, other.round),
        swell = of(swell.value, other.swell.value).dp,
        glass = of(glass, other.glass),
        tone = of(tone, other.tone),
        dull = of(dull, other.dull),
        face = of(face, other.face),
        content = of(content, other.content),
        zoom = of(zoom, other.zoom),
        rides = of(rides, other.rides),
        even = of(even, other.even),
        fall = of(fall, other.fall),
        disc = of(disc, other.disc),
        bend = of(bend, other.bend),
        past = of(past.value, other.past.value).dp,
        join = of(join.value, other.join.value).dp,
        bare = of(bare, other.bare),
        yields = of(yields, other.yields),
        warp = of(warp.value, other.warp.value).dp,
    )

    // A share stays between none and all.
    private fun withinItsShares(): MorphPose = copy(
        round = round.coerceIn(0f, 1f),
        glass = glass.coerceIn(0f, 1f),
        tone = tone.coerceIn(0f, 1f),
        dull = dull.coerceIn(0f, 1f),
        face = face.coerceIn(0f, 1f),
        content = content.coerceIn(0f, 1f),
        disc = disc.coerceIn(0f, 1f),
        bend = bend.coerceIn(0f, 1f),
        bare = bare.coerceIn(0f, 1f),
        yields = yields.coerceIn(0f, 1f),
    )

    /**
     * Returns the body's bounds.
     *
     * @param control The bounds of the control, or of the part of it the body comes out of.
     * @param panel The open panel's bounds.
     * @param swellPx The [swell], in pixels.
     * @return The bounds.
     */
    fun bodyBetween(control: Rect, panel: Rect, swellPx: Float): Rect {
        val wide = (lerp(control.width, panel.width, width) + swellPx).coerceAtLeast(1f)
        val tall = (lerp(control.height, panel.height, height) + swellPx).coerceAtLeast(1f)
        val leant = lerp(tall, wide, even)
        val away = if (panel.center.y < control.center.y) -1f else 1f
        val middle = Offset(
            lerp(control.center.x, panel.center.x, x),
            lerp(control.center.y, panel.center.y, y) + away * ((leant - tall) / 2f + panel.height * fall),
        )
        return Rect(middle - Offset(wide / 2f, leant / 2f), Size(wide, leant))
    }

    /**
     * Returns the bounds of the control's own glass.
     *
     * @param control The control's bounds.
     * @param body The body's bounds.
     * @param panel The open panel's bounds.
     * @param density The density they are measured in.
     * @param seat The bounds of the part of the control the body comes out of.
     * @return The bounds, empty while none of it shows.
     */
    fun discBeside(control: Rect, body: Rect, panel: Rect, density: Density, seat: Rect = control): Rect = when {
        disc == 0f -> Rect.Zero
        carriesDisc(isPart = seat != control) -> carriedDisc(control, body, panel)
        else -> standingDisc(control, body, panel, density, seat)
    }

    /**
     * Returns where the control's own glass flows together with the body: in its place, or a little way into a body that takes it along, whose
     * outline keeps only a trace of its corner.
     *
     * @param glass The bounds of the control's own glass.
     * @param body The body's bounds.
     * @param isPart Whether the body comes out of a part of the control.
     * @return The bounds of what joins the body.
     */
    fun jointOf(glass: Rect, body: Rect, isPart: Boolean): Rect =
        if (glass.isEmpty || !carriesDisc(isPart)) glass else glass.translate((body.center - glass.center) * JointSinks)

    /**
     * Returns the radius of the corners of the control's own glass: a capsule's while it stands by itself, and a softened square's once a body
     * takes it along.
     *
     * @param glass The bounds of that glass.
     * @param isPart Whether the body comes out of a part of the control.
     * @return The radius, in pixels.
     */
    fun discRadius(glass: Rect, isPart: Boolean): Float = glass.minDimension * if (isPart) 0.5f else lerp(CarriedCorner, 0.5f, bend)

    /**
     * Returns how far under the body's middle the content's stands.
     *
     * @param height The content's own height.
     * @return The distance, negative where it stands over it.
     */
    fun rideOf(height: Dp): Dp = (height / 2f - ContentPivot) * rides

    /**
     * Returns where the middle of the control's own glass stands before the body draws it aside: at the seat while it is a circle, and at the
     * control's middle once it is whole.
     *
     * @param control The control's bounds.
     * @param seat The bounds of the part of it the body comes out of.
     * @return The point.
     */
    fun discRest(control: Rect, seat: Rect): Offset = lerp(seat.center, control.center, disc)

    // On the corner nearest the control, drawn in sooner than it fades.
    private fun carriedDisc(control: Rect, body: Rect, panel: Rect): Rect {
        val size = discSize(control, disc * disc) * lerp(CarriedShrinks, CarriedStarts, face)
        return Rect(
            Offset(
                if (panel.center.x < control.center.x) body.right - size.width else body.left,
                if (panel.center.y < control.center.y) body.bottom - size.height else body.top,
            ),
            size,
        )
    }

    // A long control draws in to a circle.
    private fun discSize(control: Rect, share: Float): Size = Size(lerp(minOf(control.width, control.height), control.width, share), control.height)

    // Smaller and drawn towards the body on its way back.
    private fun standingDisc(control: Rect, body: Rect, panel: Rect, density: Density, seat: Rect): Rect = with(density) {
        val away = if (panel.center.y < control.center.y) past.toPx() else -past.toPx()
        val size = discSize(control, disc) * lerp(DiscFromScale, 1f, disc)
        val middle = discRest(control, seat) + (body.center - seat.center) * DiscPull + Offset(0f, away)
        Rect(middle - Offset(size.width / 2f, size.height / 2f), size).inflate(swell.toPx() / 2f)
    }

    /**
     * Returns a material as this pose shows it.
     *
     * @param whole The material.
     * @return The material, as much of it as shows.
     */
    fun clear(whole: QuvenGlassStyle): QuvenGlassStyle = whole.cleared(dull, tone, glass, bare, yields)

    /**
     * Returns the material of the control's own glass gone along with the body, which stops bending the page first and softening it as its face
     * goes.
     *
     * @param whole The control's material.
     * @return The material, as much of it as shows.
     */
    fun clearDisc(whole: QuvenGlassStyle): QuvenGlassStyle = whole.bending(bend).cleared(dull = 1f, tone = 1f, glow = 1f, bare = 1f - face * face * face)

    /**
     * Returns the material of a submenu this body takes along, which is gone, edge and all, before the body's own.
     *
     * @param whole The submenu's material.
     * @return The material, as much of it as shows.
     */
    fun clearCarried(whole: QuvenGlassStyle): QuvenGlassStyle {
        val left = ((tone - CarriedGone) / (CarriedLeaves - CarriedGone)).coerceIn(0f, 1f)
        return copy(glass = glass * left).clear(whole).run { copy(specular = specular * left) }
    }

    companion object {
        // The share of its blur below which the edge goes.
        private const val EdgeLeaves = 0.3f

        // The share of the body's tone below which a submenu goes.
        private const val CarriedLeaves = 0.4f

        // The share of the body's tone at which it is gone.
        private const val CarriedGone = 0.1f

        // The size a control's own glass comes back from.
        private const val DiscFromScale = 0.7f

        // How large a glass gone along is, at first and at last.
        private const val CarriedStarts = 0.96f
        private const val CarriedShrinks = 0.77f

        // How far into the body a glass gone along joins it.
        private const val JointSinks = 0.2f

        // How round a glass gone along is, against its size.
        private const val CarriedCorner = 0.27f

        // How far under a panel's top its content opens about.
        private val ContentPivot = 118.dp

        // The share of the way to the body the glass is drawn.
        private const val DiscPull = 0.28f

        /** Gets the pose of a closed control. */
        val Closed: MorphPose = MorphPose(0f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f, yields = 0f)

        /** Gets the pose of an open panel. */
        val Open: MorphPose = MorphPose(1f, 1f, 1f, 1f, 0f, content = 1f)
    }
}

/**
 * A movement written as the poses it passes, each at its time in milliseconds.
 *
 * The same shares fit a menu that hangs from its control and one that rises from it.
 *
 * @param begins The time the movement is played from where no finger asked for it.
 * @param leaves The latest time it is entered at, however late the panel is first drawn.
 * @param poses The poses by their times from the finger's lift, in order.
 */
internal class MorphScore(val begins: Int = 0, private val leaves: Int = begins, private val poses: Array<Pair<Int, MorphPose>>) {

    /** Gets how long the movement lasts, in milliseconds. */
    val duration: Int = poses.last().first

    /**
     * Returns the time the movement is entered at.
     *
     * @param sinceLift How long ago the finger that asked for it left, in milliseconds, or `null` where none did.
     * @return The time, in milliseconds.
     */
    fun entry(sinceLift: Float?): Float = sinceLift?.coerceIn(0f, leaves.toFloat()) ?: begins.toFloat()

    /**
     * Returns the pose at [time].
     *
     * @param time The time since the movement began, in milliseconds.
     * @return The pose, between the two it lies between.
     */
    fun at(time: Float): MorphPose {
        val next = poses.indexOfFirst { it.first >= time }
        if (next < 0) return poses.last().second
        if (next == 0) return poses.first().second
        val (from, start) = poses[next - 1]
        val (to, stop) = poses[next]
        return start.towards(stop, (time - from) / (to - from))
    }

    companion object {
        /** Gets how a menu opens out of its button. */
        val MenuOpening: MorphScore = MorphScore(
            begins = 12,
            leaves = 81,
            poses = arrayOf(
                0 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f, yields = 0f),
                12 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f, join = 0.dp, yields = 0f),
                25 to MorphPose(0f, 0f, 0f, 0f, 0.15f, 0.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 0.85f, bend = 0f, join = 0.dp, yields = 0f),
                39 to MorphPose(0f, 0f, 0f, 0f, 0.15f, 0.dp, glass = 0.1f, tone = 0f, dull = 0f, face = 0.93f, disc = 0.85f, bend = 0f, join = 0.dp, yields = 0f),
                64 to MorphPose(0.1f, 0f, -0.01f, 0f, 0.9f, glass = 0.3f, tone = 0f, dull = 0f, face = 0.75f, fall = 0.055f, disc = 0.92f, bend = 0f, join = 16.dp, yields = 0f),
                81 to MorphPose(0.288f, 0.125f, 0.135f, 0.208f, 1f, glass = 0.33f, tone = 0.15f, dull = 0.2f, face = 0.42f, even = 0.12f, fall = 0.119f, disc = 0.85f, bend = 0f, join = 24.dp, bare = 0.42f, yields = 0.08f),
                98 to MorphPose(0.403f, 0.315f, 0.27f, 0.299f, 1f, glass = 0.35f, tone = 0.19f, dull = 0.33f, face = 0.2f, content = 0.04f, zoom = 1.616f, even = 0.27f, fall = 0.104f, disc = 0.75f, bend = 0f, join = 30.dp, bare = 0.42f, yields = 0.11f),
                114 to MorphPose(0.495f, 0.535f, 0.384f, 0.414f, 1f, glass = 0.38f, tone = 0.24f, dull = 0.5f, face = 0.05f, content = 0.08f, zoom = 1.584f, even = 0.3f, fall = 0.104f, disc = 0.65f, bend = 0f, join = 36.dp, bare = 0.37f, yields = 0.13f, warp = 45.dp),
                131 to MorphPose(0.602f, 0.672f, 0.513f, 0.502f, 1f, glass = 0.37f, tone = 0.36f, dull = 0.66f, content = 0.17f, zoom = 1.55f, rides = 0.3f, even = 0.37f, fall = 0.089f, disc = 0.55f, bend = 0f, join = 36.dp, bare = 0.3f, yields = 0.27f, warp = 45.dp),
                148 to MorphPose(0.708f, 0.799f, 0.636f, 0.648f, 1f, glass = 0.45f, tone = 0.5f, dull = 0.8f, content = 0.5f, zoom = 1.49f, rides = 0.3f, even = 0.25f, fall = 0.104f, disc = 0.44f, bend = 0f, join = 36.dp, bare = 0.25f, yields = 0.43f, warp = 42.dp),
                164 to MorphPose(0.795f, 0.856f, 0.737f, 0.727f, 1f, glass = 0.62f, tone = 0.63f, dull = 0.84f, content = 0.61f, zoom = 1.42f, rides = 0.27f, even = 0.21f, fall = 0.102f, disc = 0.3f, bend = 0f, join = 36.dp, bare = 0.2f, yields = 0.54f, warp = 38.dp),
                181 to MorphPose(0.867f, 0.883f, 0.821f, 0.832f, 1f, glass = 0.8f, tone = 0.75f, dull = 0.86f, content = 0.72f, zoom = 1.34f, rides = 0.2f, even = 0.12f, fall = 0.119f, disc = 0.15f, bend = 0f, join = 36.dp, bare = 0.15f, yields = 0.64f, warp = 32.dp),
                198 to MorphPose(0.925f, 0.871f, 0.889f, 0.88f, 1f, glass = 0.93f, tone = 0.85f, dull = 0.92f, content = 0.795f, zoom = 1.265f, rides = 0.12f, even = 0.08f, fall = 0.121f, disc = 0.05f, bend = 0f, join = 36.dp, bare = 0.11f, yields = 0.75f, warp = 27.dp),
                214 to MorphPose(0.96f, 0.839f, 0.93f, 0.958f, 1f, glass = 0.97f, tone = 0.93f, dull = 0.98f, content = 0.84f, zoom = 1.205f, rides = 0.07f, even = 0.04f, fall = 0.129f, bare = 0.05f, yields = 0.93f, warp = 22.dp),
                231 to MorphPose(1.001f, 0.82f, 0.986f, 1.003f, 0.93f, content = 0.89f, zoom = 1.14f, rides = 0.03f, fall = 0.123f, bare = 0.02f, yields = 0.95f, warp = 15.dp),
                248 to MorphPose(1.012f, 0.831f, 1.003f, 1.017f, 0.83f, content = 0.93f, zoom = 1.1f, fall = 0.112f, warp = 10.dp),
                264 to MorphPose(1.025f, 0.869f, 1.024f, 1.029f, 0.68f, content = 0.97f, zoom = 1.065f, fall = 0.085f, warp = 6.dp),
                289 to MorphPose(1.029f, 0.914f, 1.031f, 1.034f, 0.5f, content = 0.98f, zoom = 1.035f, fall = 0.058f, warp = 3.dp),
                306 to MorphPose(1.031f, 0.958f, 1.035f, 1.036f, 0.4f, content = 0.99f, zoom = 1.02f, fall = 0.034f, warp = 1.5.dp),
                339 to MorphPose(1.026f, 0.991f, 1.029f, 1.031f, 0.2f, content = 0.995f, zoom = 1.01f, fall = 0.011f),
                389 to MorphPose(1.01f, 0.99f, 1.01f, 1.01f, 0.06f, content = 1f, zoom = 1.002f),
                456 to MorphPose(1f, 0.99f, 1f, 1.01f, 0f, content = 1f),
                578 to MorphPose.Open,
            ),
        )

        /** Gets how a menu closes back into its button. */
        val MenuClosing: MorphScore = MorphScore(
            leaves = 60,
            poses = arrayOf(
                0 to MorphPose.Open,
                26 to MorphPose(0.992f, 0.92f, 0.988f, 0.983f, 0.15f, tone = 0.8f, dull = 0.82f, content = 0.91f, zoom = 1.065f, even = 0.01f, fall = 0.05f, bare = 0.42f, yields = 0.53f),
                43 to MorphPose(0.945f, 0.861f, 0.931f, 0.927f, 0.3f, glass = 0.92f, tone = 0.61f, dull = 0.71f, content = 0.66f, zoom = 1.19f, even = 0.05f, fall = 0.125f, bare = 0.68f, yields = 0.28f),
                60 to MorphPose(0.875f, 0.809f, 0.846f, 0.847f, 0.45f, glass = 0.78f, tone = 0.51f, dull = 0.67f, content = 0.38f, zoom = 1.38f, even = 0.11f, fall = 0.166f, bare = 0.67f, yields = 0.21f),
                77 to MorphPose(0.806f, 0.779f, 0.77f, 0.78f, 0.5f, glass = 0.69f, tone = 0.45f, dull = 0.62f, content = 0.24f, zoom = 1.55f, even = 0.15f, fall = 0.176f, bare = 0.59f, yields = 0.19f),
                93 to MorphPose(0.733f, 0.758f, 0.684f, 0.71f, 0.55f, glass = 0.64f, tone = 0.38f, dull = 0.53f, content = 0.12f, zoom = 1.65f, even = 0.21f, fall = 0.153f, bare = 0.47f, yields = 0.17f),
                111 to MorphPose(0.64f, 0.742f, 0.577f, 0.599f, 0.6f, glass = 0.55f, tone = 0.31f, dull = 0.42f, content = 0.03f, zoom = 1.7f, even = 0.28f, fall = 0.113f, disc = 0.15f, join = 120.dp, bare = 0.38f, yields = 0.13f),
                136 to MorphPose(0.518f, 0.705f, 0.434f, 0.455f, 0.72f, glass = 0.43f, tone = 0.2f, dull = 0.31f, face = 0.1f, even = 0.35f, fall = 0.048f, disc = 0.2f, past = 1.5.dp, join = 120.dp, bare = 0.38f, yields = 0.11f),
                153 to MorphPose(0.43f, 0.62f, 0.33f, 0.331f, 0.8f, glass = 0.34f, tone = 0.16f, dull = 0.25f, face = 0.2f, even = 0.38f, fall = 0.018f, disc = 0.33f, past = 7.dp, join = 105.dp, bare = 0.34f, yields = 0.08f),
                170 to MorphPose(0.355f, 0.55f, 0.245f, 0.215f, 0.9f, glass = 0.22f, tone = 0.14f, dull = 0.18f, face = 0.27f, even = 0.4f, fall = 0.02f, disc = 0.42f, past = 9.2.dp, join = 100.dp, bare = 0.28f, yields = 0.05f),
                186 to MorphPose(0.3f, 0.25f, 0.17f, 0.125f, 1f, glass = 0.33f, tone = 0.1f, dull = 0.02f, face = 0.33f, even = 0.4f, fall = 0.05f, disc = 0.54f, past = 9.2.dp, join = 80.dp, bare = 0.2f, yields = 0f),
                203 to MorphPose(0.24f, 0.08f, 0.1f, 0.08f, 1f, glass = 0.27f, tone = 0.07f, dull = 0f, face = 0.47f, even = 0.4f, fall = 0.06f, disc = 0.62f, past = 9.2.dp, join = 64.dp, bare = 0.2f, yields = 0f),
                220 to MorphPose(0.18f, 0.03f, 0.05f, 0.03f, 1f, glass = 0.2f, tone = 0.06f, dull = 0f, face = 0.65f, even = 0.4f, fall = 0.03f, disc = 0.71f, past = 7.5.dp, join = 64.dp, bare = 0.2f, yields = 0f),
                236 to MorphPose(0.11f, 0f, 0.01f, 0f, 1f, glass = 0.12f, tone = 0.03f, dull = 0f, face = 0.77f, disc = 0.75f, past = 6.dp, bare = 0.2f, yields = 0f),
                253 to MorphPose(0.06f, 0f, 0f, 0f, 1f, glass = 0.04f, tone = 0f, dull = 0f, face = 0.83f, disc = 0.8f, past = 4.75.dp, bare = 0.2f, yields = 0f),
                270 to MorphPose(0.023f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.88f, disc = 0.84f, past = 4.75.dp, yields = 0f),
                300 to MorphPose(0.013f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.95f, disc = 0.91f, past = 4.dp, yields = 0f),
                340 to MorphPose(0.005f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.98f, disc = 0.95f, past = 2.5.dp, yields = 0f),
                400 to MorphPose.Closed,
            ),
        )
    }
}

/** Plays a [MorphScore] forwards as a panel opens and another as it closes, turning back smoothly where one cuts the other short. */
@Stable
internal class MorphPlayer {

    private var time by mutableFloatStateOf(0f)
    private var entry = 0f
    private var score: MorphScore? by mutableStateOf(null)
    private var rest: MorphPose by mutableStateOf(MorphPose.Closed)
    private var lean: MorphPose? = null

    /** Gets a value indicating whether a movement is under way or the panel stands open. */
    val isShown: Boolean
        get() = score != null || rest == MorphPose.Open

    /** Gets the pose at this frame. */
    val pose: MorphPose
        get() {
            val playing = score ?: return rest
            val now = time
            return playing.at(now).leaning(lean ?: return playing.at(now), 1f - smoothstep(0f, LeanMillis, now - entry))
        }

    /**
     * Plays [next], from the pose shown now, and comes to rest at its last one.
     *
     * @param next The movement.
     * @param touch The finger that may have asked for it, whose lift its time is counted from, or `null` for none.
     * @param delayMillis How much later it sets off.
     */
    suspend fun play(next: MorphScore, touch: OpeningTouch? = null, delayMillis: Int = 0) {
        val from = pose
        val cutsShort = score != null
        val pace = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        val first = withFrameNanos { frame ->
            entry = next.entry(touch?.millisSinceLift(frame)) - delayMillis
            // A movement that cuts another short starts from its pose.
            lean = if (cutsShort) from.since(next.at(entry)) else null
            time = if (pace > 0f) entry else next.duration.toFloat()
            score = next
            frame
        }
        while (time < next.duration) withFrameNanos { time = entry + (it - first) / NanosPerMilli.toFloat() / pace }
        rest = next.at(next.duration.toFloat())
        score = null
        lean = null
    }

    /**
     * Comes to rest at [pose] at once.
     *
     * @param pose The pose.
     */
    fun settle(pose: MorphPose) {
        score = null
        lean = null
        rest = pose
    }

    private companion object {
        const val LeanMillis = 140f
    }
}
