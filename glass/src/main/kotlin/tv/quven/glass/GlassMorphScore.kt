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
 * @property zoom How much larger than its own size the content stands.
 * @property even How far the body's height leans towards its width, which keeps a body that grows nearly as round as a drop.
 * @property fall How far the edge next to the control hangs off its place, as a share of the panel's height.
 * @property disc How much of the control's own glass shows apart from the body's: it stays on its corner as the body leaves, and stands
 * beside it before the body is gone.
 * @property bend How much the control's own glass bends the page, as it does whole until its body leaves.
 * @property past How far the control's own glass stands past its place as it lands, away from the panel.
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
    val even: Float = 0f,
    val fall: Float = 0f,
    val disc: Float = 0f,
    val bend: Float = 1f,
    val past: Dp = 0.dp,
) {

    /** Gets how much of the glass's edge shows, which goes last. */
    val edge: Float
        get() = (glass / EdgeLeaves).coerceAtMost(1f)

    /** Gets a value indicating whether the body takes the control's own glass along, flattened, rather than leaves it standing. */
    val isCarried: Boolean
        get() = bend < 1f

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
        even = of(even, other.even),
        fall = of(fall, other.fall),
        disc = of(disc, other.disc),
        bend = of(bend, other.bend),
        past = of(past.value, other.past.value).dp,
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
    )

    /**
     * Returns the body's bounds.
     *
     * @param control The control's bounds.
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
     * @return The bounds, empty while none of it shows.
     */
    fun discBeside(control: Rect, body: Rect, panel: Rect, density: Density): Rect = when {
        disc == 0f -> Rect.Zero
        isCarried -> carriedDisc(control, body, panel)
        else -> standingDisc(control, body, panel, density)
    }

    // On the corner of the body that lies nearest the control.
    private fun carriedDisc(control: Rect, body: Rect, panel: Rect): Rect = Rect(
        Offset(
            if (panel.center.x < control.center.x) body.right - control.width else body.left,
            if (panel.center.y < control.center.y) body.bottom - control.height else body.top,
        ),
        control.size,
    )

    // Smaller and drawn towards the body on its way back.
    private fun standingDisc(control: Rect, body: Rect, panel: Rect, density: Density): Rect = with(density) {
        val away = if (panel.center.y < control.center.y) past.toPx() else -past.toPx()
        val size = control.size * lerp(DiscFromScale, 1f, disc)
        val middle = lerp(control.center, body.center, DiscPull) + Offset(0f, away)
        Rect(middle - Offset(size.width / 2f, size.height / 2f), size).inflate(swell.toPx() / 2f)
    }

    /**
     * Returns a material as this pose shows it.
     *
     * @param whole The material.
     * @return The material, as much of it as shows.
     */
    fun clear(whole: QuvenGlassStyle): QuvenGlassStyle = whole.cleared(dull, tone, glass)

    /**
     * Returns the material of a submenu this body takes along, which is gone, edge and all, before the body's own.
     *
     * @param whole The submenu's material.
     * @return The material, as much of it as shows.
     */
    fun clearCarried(whole: QuvenGlassStyle): QuvenGlassStyle {
        val left = (tone / CarriedLeaves).coerceAtMost(1f)
        return copy(glass = glass * left).clear(whole).run { copy(specular = specular * left) }
    }

    companion object {
        // The share of its blur below which the edge goes.
        private const val EdgeLeaves = 0.3f

        // The share of the body's tone below which a submenu goes.
        private const val CarriedLeaves = 0.4f

        // The size a control's own glass comes back from.
        private const val DiscFromScale = 0.8f

        // The share of the way to the body the glass is drawn.
        private const val DiscPull = 0.28f

        /** Gets the pose of a closed control. */
        val Closed: MorphPose = MorphPose(0f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f)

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
                0 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f),
                12 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f),
                25 to MorphPose(0f, 0f, 0f, 0f, 0.55f, 0.dp, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 0.85f, bend = 0f),
                39 to MorphPose(0f, 0f, 0f, 0f, 0.6f, 0.dp, glass = 0.1f, tone = 0f, dull = 0f, face = 0.93f, disc = 0.85f, bend = 0f),
                64 to MorphPose(0.1f, 0f, -0.01f, 0f, 0.9f, glass = 0.3f, tone = 0f, dull = 0f, face = 0.75f, fall = 0.055f, disc = 0.66f, bend = 0f),
                81 to MorphPose(0.288f, 0.125f, 0.135f, 0.208f, 1f, glass = 0.45f, tone = 0.01f, dull = 0f, face = 0.42f, zoom = 1.25f, even = 0.12f, fall = 0.119f, disc = 0.45f, bend = 0f),
                98 to MorphPose(0.403f, 0.315f, 0.27f, 0.299f, 1f, glass = 0.53f, tone = 0.07f, dull = 0f, face = 0.2f, content = 0.02f, zoom = 1.25f, even = 0.27f, fall = 0.104f, disc = 0.24f, bend = 0f),
                114 to MorphPose(0.495f, 0.535f, 0.384f, 0.414f, 1f, glass = 0.68f, tone = 0.17f, dull = 0f, face = 0.05f, content = 0.05f, zoom = 1.25f, even = 0.3f, fall = 0.104f, disc = 0.11f, bend = 0f),
                131 to MorphPose(0.602f, 0.672f, 0.513f, 0.502f, 1f, glass = 0.8f, tone = 0.24f, dull = 0f, content = 0.1f, zoom = 1.23f, even = 0.37f, fall = 0.089f, disc = 0.04f, bend = 0f),
                148 to MorphPose(0.708f, 0.799f, 0.636f, 0.648f, 1f, glass = 0.9f, tone = 0.35f, dull = 0f, content = 0.18f, zoom = 1.21f, even = 0.25f, fall = 0.104f),
                164 to MorphPose(0.795f, 0.856f, 0.737f, 0.727f, 1f, glass = 0.97f, tone = 0.48f, dull = 0f, content = 0.3f, zoom = 1.2f, even = 0.21f, fall = 0.102f),
                181 to MorphPose(0.867f, 0.883f, 0.821f, 0.832f, 1f, tone = 0.63f, dull = 0.05f, content = 0.45f, zoom = 1.175f, even = 0.12f, fall = 0.119f),
                198 to MorphPose(0.925f, 0.871f, 0.889f, 0.88f, 0.97f, tone = 0.77f, dull = 0.3f, content = 0.62f, zoom = 1.15f, even = 0.08f, fall = 0.121f),
                214 to MorphPose(0.96f, 0.839f, 0.93f, 0.958f, 0.8f, tone = 0.9f, dull = 0.8f, content = 0.75f, zoom = 1.135f, even = 0.04f, fall = 0.129f),
                231 to MorphPose(1.001f, 0.82f, 0.986f, 1.003f, 0.72f, tone = 0.97f, content = 0.87f, zoom = 1.11f, fall = 0.123f),
                248 to MorphPose(1.012f, 0.831f, 1.003f, 1.017f, 0.65f, content = 0.93f, zoom = 1.095f, fall = 0.112f),
                264 to MorphPose(1.025f, 0.869f, 1.024f, 1.029f, 0.5f, content = 0.97f, zoom = 1.075f, fall = 0.085f),
                289 to MorphPose(1.029f, 0.914f, 1.031f, 1.034f, 0.32f, content = 0.98f, zoom = 1.06f, fall = 0.058f),
                306 to MorphPose(1.031f, 0.958f, 1.035f, 1.036f, 0.22f, content = 0.99f, zoom = 1.05f, fall = 0.034f),
                339 to MorphPose(1.026f, 0.991f, 1.029f, 1.031f, 0.14f, content = 0.995f, zoom = 1.025f, fall = 0.011f),
                389 to MorphPose(1.01f, 0.99f, 1.01f, 1.01f, 0.04f, content = 1f, zoom = 1.003f),
                456 to MorphPose(1f, 0.99f, 1f, 1.01f, 0f, content = 1f),
                578 to MorphPose.Open,
            ),
        )

        /** Gets how a menu closes back into its button. */
        val MenuClosing: MorphScore = MorphScore(
            leaves = 60,
            poses = arrayOf(
                0 to MorphPose.Open,
                26 to MorphPose(0.992f, 0.92f, 0.988f, 0.983f, 0.15f, tone = 0.93f, dull = 0.5f, content = 0.97f, zoom = 1.035f, even = 0.01f, fall = 0.05f),
                43 to MorphPose(0.945f, 0.861f, 0.931f, 0.927f, 0.3f, glass = 0.8f, tone = 0.82f, dull = 0.05f, content = 0.86f, zoom = 1.12f, even = 0.05f, fall = 0.125f),
                60 to MorphPose(0.875f, 0.809f, 0.846f, 0.847f, 0.45f, glass = 0.66f, tone = 0.55f, dull = 0f, content = 0.5f, zoom = 1.16f, even = 0.11f, fall = 0.166f),
                77 to MorphPose(0.806f, 0.779f, 0.77f, 0.78f, 0.5f, glass = 0.6f, tone = 0.45f, dull = 0f, content = 0.22f, zoom = 1.2f, even = 0.15f, fall = 0.176f),
                93 to MorphPose(0.733f, 0.758f, 0.684f, 0.71f, 0.55f, glass = 0.6f, tone = 0.38f, dull = 0f, content = 0.1f, zoom = 1.22f, even = 0.21f, fall = 0.153f),
                111 to MorphPose(0.64f, 0.742f, 0.577f, 0.599f, 0.6f, glass = 0.6f, tone = 0.29f, dull = 0f, zoom = 1.22f, even = 0.28f, fall = 0.113f),
                136 to MorphPose(0.518f, 0.705f, 0.434f, 0.455f, 0.72f, glass = 0.6f, tone = 0.14f, dull = 0f, even = 0.35f, fall = 0.048f, disc = 0.1f),
                153 to MorphPose(0.43f, 0.62f, 0.33f, 0.331f, 0.8f, glass = 0.6f, tone = 0.1f, dull = 0f, even = 0.38f, fall = 0.018f, disc = 0.25f),
                170 to MorphPose(0.355f, 0.44f, 0.245f, 0.215f, 0.9f, glass = 0.5f, tone = 0.05f, dull = 0f, face = 0.05f, even = 0.4f, fall = 0.02f, disc = 0.42f),
                186 to MorphPose(0.3f, 0.25f, 0.17f, 0.125f, 1f, glass = 0.43f, tone = 0.02f, dull = 0f, face = 0.15f, even = 0.4f, fall = 0.05f, disc = 0.58f, past = 1.dp),
                203 to MorphPose(0.24f, 0.08f, 0.1f, 0.08f, 1f, glass = 0.31f, tone = 0f, dull = 0f, face = 0.3f, even = 0.4f, fall = 0.06f, disc = 0.7f, past = 2.5.dp),
                220 to MorphPose(0.18f, 0.03f, 0.05f, 0.03f, 1f, glass = 0.17f, tone = 0f, dull = 0f, face = 0.5f, even = 0.4f, fall = 0.03f, disc = 0.78f, past = 3.7.dp),
                236 to MorphPose(0.11f, 0f, 0.01f, 0f, 1f, glass = 0.05f, tone = 0f, dull = 0f, face = 0.68f, disc = 0.83f, past = 4.5.dp),
                253 to MorphPose(0.06f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.85f, disc = 0.87f, past = 4.75.dp),
                270 to MorphPose(0.023f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.95f, disc = 0.91f, past = 4.75.dp),
                300 to MorphPose(0.013f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 0.97f, past = 4.dp),
                340 to MorphPose(0.005f, 0f, 0f, 0f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 1f, disc = 1f, past = 2.5.dp),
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
     */
    suspend fun play(next: MorphScore, touch: OpeningTouch? = null) {
        val from = pose
        val cutsShort = score != null
        val pace = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        val first = withFrameNanos { frame ->
            entry = next.entry(touch?.millisSinceLift(frame))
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
