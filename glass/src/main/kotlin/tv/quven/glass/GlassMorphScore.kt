package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * How a control's glass and the panel it turns into stand at one moment: one body of glass, which leaves the control, travels
 * and grows. The first four are shares of the way from the control's bounds to the panel's, past either end where the body
 * swings past it.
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
        val middleX = lerp(control.center.x, panel.center.x, x)
        val middleY = lerp(control.center.y, panel.center.y, y)
        val halfWidth = (lerp(control.width, panel.width, width) + swellPx).coerceAtLeast(1f) / 2f
        val halfHeight = (lerp(control.height, panel.height, height) + swellPx).coerceAtLeast(1f) / 2f
        return Rect(middleX - halfWidth, middleY - halfHeight, middleX + halfWidth, middleY + halfHeight)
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
 * It is a record of the system's, not a spring: read frame by frame from an iPhone with iOS 27 over a flat grey, where the same
 * shares fit a menu that hangs from its control and one that rises from it.
 *
 * @param begins The time the movement is played from: what comes before is the system's own wait for the touch, which composing
 * the panel takes here.
 * @param poses The poses by their times, in order.
 */
internal class MorphScore(val begins: Int = 0, private val poses: Array<Pair<Int, MorphPose>>) {

    /** Gets how long the movement lasts, in milliseconds. */
    val duration: Int = poses.last().first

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
        )
    }

    companion object {
        /** Gets how a menu opens out of its button. */
        val MenuOpening: MorphScore = MorphScore(
            begins = 42,
            poses = arrayOf(
                0 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, lit = 1f, face = 1f),
                42 to MorphPose(0f, 0f, 0f, 0f, 1f, 8.dp, lit = 1f, face = 1f),
                59 to MorphPose(0f, 0f, 0f, 0f, 0.55f, 0.dp, lit = 0.72f, face = 1f),
                75 to MorphPose(0f, 0f, 0f, 0f, 0.6f, 0.dp, lit = 0.7f, face = 0.9f),
                92 to MorphPose(0.06f, 0.09f, -0.015f, -0.045f, 0.9f, lit = 0.5f, face = 0.45f),
                117 to MorphPose(0.14f, 0.33f, 0.01f, 0f, 1f, lit = 0.3f, glass = 0.8f, face = 0.1f),
                134 to MorphPose(0.25f, 0.955f, 0.12f, 0.55f, 1f, lit = 0.05f, glass = 0.6f, content = 0.02f, zoom = 1.2f),
                150 to MorphPose(0.45f, 1.155f, 0.36f, 0.71f, 1f, glass = 0.65f, content = 0.08f, zoom = 1.18f),
                167 to MorphPose(0.71f, 1.29f, 0.61f, 0.82f, 1f, glass = 0.7f, content = 0.16f, zoom = 1.16f),
                184 to MorphPose(0.8f, 1.344f, 0.727f, 0.9f, 1f, glass = 0.76f, content = 0.28f, zoom = 1.14f),
                200 to MorphPose(0.866f, 1.355f, 0.814f, 0.955f, 1f, glass = 0.85f, content = 0.5f, zoom = 1.12f),
                217 to MorphPose(0.918f, 1.33f, 0.876f, 0.98f, 1f, glass = 0.94f, content = 0.74f, zoom = 1.095f),
                234 to MorphPose(0.959f, 1.28f, 0.928f, 0.99f, 0.97f, content = 0.8f, zoom = 1.07f),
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
            poses = arrayOf(
                0 to MorphPose.Open,
                17 to MorphPose(0.943f, 1.32f, 0.933f, 0.99f, 0.3f, glass = 0.9f, content = 0.6f),
                33 to MorphPose(0.876f, 1.467f, 0.845f, 0.956f, 0.45f, glass = 0.8f, content = 0.34f, zoom = 0.99f),
                67 to MorphPose(0.737f, 1.44f, 0.686f, 0.867f, 0.55f, glass = 0.6f, content = 0.1f, zoom = 0.97f),
                83 to MorphPose(0.5f, 1.31f, 0.438f, 0.8f, 0.7f, glass = 0.5f, content = 0f, zoom = 0.95f),
                100 to MorphPose(0.37f, 1.13f, 0.258f, 0.711f, 0.9f, glass = 0.4f, zoom = 0.95f),
                117 to MorphPose(0.134f, 0.945f, -0.02f, 0.611f, 1f, glass = 0.45f, zoom = 0.95f),
                133 to MorphPose(0.113f, 0.033f, -0.062f, -0.167f, 1f, glass = 0.85f, face = 0.05f),
                150 to MorphPose(0.098f, -0.01f, -0.046f, -0.12f, 1f, face = 0.12f),
                167 to MorphPose(0.082f, -0.04f, -0.041f, -0.09f, 1f, face = 0.2f),
                200 to MorphPose(0.052f, -0.09f, -0.031f, -0.044f, 1f, face = 0.46f),
                233 to MorphPose(0.026f, -0.09f, -0.015f, -0.02f, 1f, face = 0.7f),
                267 to MorphPose(0.01f, -0.09f, -0.01f, 0f, 1f, face = 0.85f),
                300 to MorphPose(0.005f, -0.067f, -0.005f, 0f, 1f, face = 0.96f),
                350 to MorphPose(0f, -0.033f, 0f, 0.01f, 1f, face = 1f),
                420 to MorphPose.Closed,
            ),
        )
    }
}

/** Plays a [MorphScore] forwards as a panel opens and another as it closes, turning back smoothly where one cuts the other short. */
@Stable
internal class MorphPlayer {

    private val time = Animatable(0f)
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
            val now = time.value
            return playing.at(now).leaning(lean ?: return playing.at(now), 1f - smoothstep(0f, LeanMillis, now - playing.begins))
        }

    /**
     * Plays [next], from the pose shown now, and comes to rest at its last one.
     *
     * @param next The movement.
     */
    suspend fun play(next: MorphScore) {
        val from = pose
        // A movement begun from rest is played as written; one that cuts another short leans on where that one was.
        lean = if (score == null) null else from.since(next.at(next.begins.toFloat()))
        time.snapTo(next.begins.toFloat())
        score = next
        time.animateTo(next.duration.toFloat(), tween(next.duration - next.begins, easing = LinearEasing))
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
