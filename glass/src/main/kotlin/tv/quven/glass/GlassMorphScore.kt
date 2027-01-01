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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * @property lit How brightly the control's press still lights the glass.
 * @property glass How much of the glass shows.
 * @property face How much of the control's own face shows.
 * @property content How much of the panel's content shows, which is blurred the less the more of it does.
 * @property zoom How much larger than its own size the content stands.
 * @property even How far the body's height leans towards its width, which keeps a body that grows nearly as round as a drop.
 * @property fall How far the edge next to the control hangs off its place, as a share of the panel's height.
 */
internal data class MorphPose(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val round: Float,
    val swell: Dp = 0.dp,
    val lit: Float = 0f,
    val glass: Float = 1f,
    val face: Float = 0f,
    val content: Float = 0f,
    val zoom: Float = 1f,
    val even: Float = 0f,
    val fall: Float = 0f,
) {

    /**
     * Returns this pose moved by [share] of [away], as a body turned back on its way is.
     *
     * @param away The pose to lean towards, as a difference from rest.
     * @param share How much of it is left, from 0 to 1.
     * @return The pose.
     */
    fun leaning(away: MorphPose, share: Float): MorphPose = if (share <= 0f) this else copy(
        x = x + away.x * share,
        y = y + away.y * share,
        width = width + away.width * share,
        height = height + away.height * share,
        round = (round + away.round * share).coerceIn(0f, 1f),
        glass = (glass + away.glass * share).coerceIn(0f, 1f),
        face = (face + away.face * share).coerceIn(0f, 1f),
        content = (content + away.content * share).coerceIn(0f, 1f),
        zoom = zoom + away.zoom * share,
    )

    /**
     * Returns what this pose is ahead of [other].
     *
     * @param other The pose to measure from.
     * @return The difference, property by property.
     */
    fun since(other: MorphPose): MorphPose = MorphPose(
        x - other.x, y - other.y, width - other.width, height - other.height, round - other.round,
        glass = glass - other.glass, face = face - other.face, content = content - other.content, zoom = zoom - other.zoom,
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

    companion object {
        /** Gets the pose of a closed control. */
        val Closed: MorphPose = MorphPose(0f, 0f, 0f, 0f, 1f, face = 1f)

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
        val share = (time - from) / (to - from)
        return MorphPose(
            x = lerp(start.x, stop.x, share),
            y = lerp(start.y, stop.y, share),
            width = lerp(start.width, stop.width, share),
            height = lerp(start.height, stop.height, share),
            round = lerp(start.round, stop.round, share),
            swell = androidx.compose.ui.unit.lerp(start.swell, stop.swell, share),
            lit = lerp(start.lit, stop.lit, share),
            glass = lerp(start.glass, stop.glass, share),
            face = lerp(start.face, stop.face, share),
            content = lerp(start.content, stop.content, share),
            zoom = lerp(start.zoom, stop.zoom, share),
            even = lerp(start.even, stop.even, share),
            fall = lerp(start.fall, stop.fall, share),
        )
    }

    companion object {
        /** Gets how a menu opens out of its button. */
        val MenuOpening: MorphScore = MorphScore(
            begins = 42,
            leaves = 117,
            poses = arrayOf(
                0 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, lit = 1f, face = 1f),
                42 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, lit = 1f, face = 1f),
                59 to MorphPose(0f, 0f, 0f, 0f, 0.55f, 0.dp, lit = 0.72f, face = 1f),
                75 to MorphPose(0f, 0f, 0f, 0f, 0.6f, 0.dp, lit = 0.7f, face = 0.9f),
                100 to MorphPose(0.1f, 0f, -0.01f, 0f, 0.9f, lit = 0.45f, face = 0.35f, fall = 0.055f),
                117 to MorphPose(0.275f, 0.15f, 0.15f, 0.15f, 1f, lit = 0.3f, glass = 0.8f, face = 0.1f, even = 0.35f, fall = 0.085f),
                134 to MorphPose(0.395f, 0.26f, 0.26f, 0.26f, 1f, lit = 0.05f, glass = 0.6f, content = 0.02f, zoom = 1.2f, even = 0.3f, fall = 0.11f),
                150 to MorphPose(0.48f, 0.37f, 0.37f, 0.37f, 1f, glass = 0.65f, content = 0.08f, zoom = 1.18f, even = 0.3f, fall = 0.13f),
                167 to MorphPose(0.61f, 0.5f, 0.5f, 0.5f, 1f, glass = 0.7f, content = 0.16f, zoom = 1.16f, even = 0.25f, fall = 0.14f),
                184 to MorphPose(0.715f, 0.63f, 0.63f, 0.63f, 1f, glass = 0.76f, content = 0.28f, zoom = 1.14f, even = 0.2f, fall = 0.145f),
                200 to MorphPose(0.825f, 0.755f, 0.755f, 0.755f, 1f, glass = 0.85f, content = 0.5f, zoom = 1.12f, even = 0.14f, fall = 0.14f),
                217 to MorphPose(0.88f, 0.84f, 0.84f, 0.84f, 1f, glass = 0.94f, content = 0.74f, zoom = 1.095f, even = 0.1f, fall = 0.13f),
                234 to MorphPose(0.94f, 0.91f, 0.91f, 0.91f, 0.97f, content = 0.8f, zoom = 1.07f, even = 0.05f, fall = 0.1f),
                250 to MorphPose(0.995f, 1.23f, 0.985f, 1.01f, 0.8f, content = 0.83f, zoom = 1.055f),
                267 to MorphPose(1.01f, 1.18f, 1f, 1.01f, 0.72f, content = 0.86f, zoom = 1.04f),
                284 to MorphPose(1.02f, 1.12f, 1.01f, 1.01f, 0.65f, content = 0.89f, zoom = 1.025f),
                300 to MorphPose(1.026f, 1.09f, 1.026f, 1.02f, 0.5f, content = 0.92f, zoom = 1.015f),
                325 to MorphPose(1.026f, 1.055f, 1.026f, 1.01f, 0.32f, content = 0.95f, zoom = 1.005f),
                342 to MorphPose(1.026f, 1.03f, 1.026f, 1.01f, 0.22f, content = 0.97f),
                375 to MorphPose(1.02f, 1f, 1.02f, 1.02f, 0.14f, content = 0.98f),
                425 to MorphPose(1.01f, 0.99f, 1.01f, 1.01f, 0.04f, content = 0.99f),
                492 to MorphPose(1f, 0.99f, 1f, 1.01f, 0f, content = 1f),
                590 to MorphPose.Open,
            ),
        )

        /** Gets how a menu closes back into its button. */
        val MenuClosing: MorphScore = MorphScore(
            begins = 40,
            leaves = 72,
            poses = arrayOf(
                0 to MorphPose.Open,
                40 to MorphPose.Open,
                56 to MorphPose(0.943f, 1.32f, 0.933f, 0.99f, 0.3f, glass = 0.9f, content = 0.6f),
                72 to MorphPose(0.876f, 1.467f, 0.845f, 0.956f, 0.45f, glass = 0.8f, content = 0.34f, zoom = 0.99f),
                112 to MorphPose(0.737f, 1.44f, 0.686f, 0.867f, 0.55f, glass = 0.6f, content = 0.1f, zoom = 0.97f),
                142 to MorphPose(0.5f, 1.31f, 0.438f, 0.8f, 0.7f, glass = 0.5f, content = 0f, zoom = 0.95f),
                158 to MorphPose(0.37f, 1.13f, 0.258f, 0.711f, 0.9f, glass = 0.4f, zoom = 0.95f),
                178 to MorphPose(0.134f, 0.945f, -0.02f, 0.611f, 1f, glass = 0.45f, zoom = 0.95f),
                192 to MorphPose(0.113f, 0.033f, -0.062f, -0.167f, 1f, glass = 0.85f, face = 0.05f),
                200 to MorphPose(0.098f, -0.01f, -0.046f, -0.12f, 1f, face = 0.12f),
                212 to MorphPose(0.082f, -0.04f, -0.041f, -0.09f, 1f, face = 0.2f),
                240 to MorphPose(0.052f, -0.09f, -0.031f, -0.044f, 1f, face = 0.46f),
                273 to MorphPose(0.026f, -0.09f, -0.015f, -0.02f, 1f, face = 0.7f),
                307 to MorphPose(0.01f, -0.09f, -0.01f, 0f, 1f, face = 0.85f),
                340 to MorphPose(0.005f, -0.067f, -0.005f, 0f, 1f, face = 0.96f),
                390 to MorphPose(0f, -0.033f, 0f, 0.01f, 1f, face = 1f),
                460 to MorphPose.Closed,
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
