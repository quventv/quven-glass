package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.LayoutCoordinates
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * What a finger does on a glass menu: the rows it can reach, how many of them are pressed, the row a sliding finger
 * lights, and whether the menu is taller than its room and scrolls.
 *
 * @param scroll The menu's scrolling.
 */
internal class MenuTouch(private val scroll: ScrollState) {

    private var pressed: MenuRow? by mutableStateOf(null)

    /**
     * Holds [row] for as long as the caller waits.
     *
     * @param row The row pressed.
     */
    suspend fun holdRow(row: MenuRow) {
        pressed = row
        try {
            awaitCancellation()
        } finally {
            if (pressed === row) pressed = null
        }
    }

    /** Gets the row a finger holds, pressing it or sliding over it, or `null` for none. */
    val held: MenuRow?
        get() = scrubbed ?: pressed.takeUnless { isScrubbing }

    /** Gets or sets the row a sliding finger lights, or `null` for none. */
    var scrubbed: MenuRow? by mutableStateOf(null)

    /** Gets or sets a value indicating whether a finger slides along the menu. */
    var isScrubbing: Boolean by mutableStateOf(false)

    /** Gets or sets where the menu stands, or `null` before it is placed. */
    var menu: LayoutCoordinates? = null

    /** Gets the rows the menu holds, in the order they joined it. */
    val rows: MutableList<MenuRow> = mutableListOf()

    /** Gets a value indicating whether the menu is taller than its room and scrolls. */
    val scrolls: Boolean
        get() = scroll.maxValue > 0

    /** Gets a value indicating whether a row is pressed or a finger slides along the menu. */
    val isTouched: Boolean
        get() = pressed != null || isScrubbing

    /**
     * Returns where [row] stands.
     *
     * @param row A row of the menu.
     * @return Its bounds in the menu's coordinates, or `null` while either is not placed.
     */
    fun boundsOf(row: MenuRow): Rect? {
        val menu = menu?.takeIf { it.isAttached } ?: return null
        return row.coordinates?.takeIf { it.isAttached }?.let { menu.localBoundingBoxOf(it, clipBounds = false) }
    }

    /**
     * Returns the row under [position] that can be chosen.
     *
     * @param position A point in the menu's coordinates.
     * @return The row, or `null` where none stands or the one there is disabled.
     */
    fun rowAt(position: Offset): MenuRow? = rows.firstOrNull { it.enabled && boundsOf(it)?.contains(position) == true }
}

/**
 * The light over the row a finger holds: it gathers once the finger has rested a moment, as a touch that goes on at once never lights the first
 * row, and glides with it from row to row.
 */
@Stable
internal class RowCapsule {

    private val light = Animatable(0f)
    private val top = Animatable(0f)
    private var height by mutableFloatStateOf(0f)

    /**
     * Follows the rows held in a menu for as long as the caller waits.
     *
     * @param touch What the menu knows of the finger.
     */
    suspend fun follow(touch: MenuTouch) = coroutineScope {
        launch {
            snapshotFlow { touch.held != null }.collectLatest { held ->
                if (held) light.animateTo(1f, tween(GatherMillis, delayMillis = if (light.value > 0f) 0 else RestMillis)) else light.snapTo(0f)
            }
        }
        snapshotFlow { touch.held }.collectLatest { row ->
            val bounds = row?.let(touch::boundsOf) ?: return@collectLatest
            height = bounds.height
            if (light.value > 0f) top.animateTo(bounds.top, Glide) else top.snapTo(bounds.top)
        }
    }

    /**
     * Draws the light over the menu's glass, under its words.
     *
     * @param metrics The layout of the menu's rows.
     * @param color The light it adds.
     */
    fun DrawScope.draw(metrics: QuvenGlassMenuMetrics, color: Color) {
        if (light.value > 0f) drawRowLight(metrics, color, light.value, Rect(0f, top.value, size.width, top.value + height))
    }

    // Read on an iPhone with iOS 27: a held row's light by itself, and a finger sliding over three rows.
    private companion object {
        const val RestMillis = 150
        const val GatherMillis = 220
        val Glide = spring<Float>(dampingRatio = 0.65f, stiffness = 900f)
    }
}

/**
 * Adds the light of a row to what the glass shows, which a white mixed in would take the colour from.
 *
 * @param metrics The layout of the menu's rows.
 * @param color The light.
 * @param share How much of it, from 0 to 1.
 * @param row The row's bounds.
 */
internal fun DrawScope.drawRowLight(metrics: QuvenGlassMenuMetrics, color: Color, share: Float, row: Rect) {
    val inset = metrics.highlightInset.toPx()
    val sliver = metrics.highlightSliver.toPx()
    val capsule = Size(row.width - 2f * inset, row.height - 2f * sliver)
    drawRoundRect(color, Offset(row.left + inset, row.top + sliver), capsule, CornerRadius(capsule.height / 2f), alpha = share, blendMode = BlendMode.Plus)
}

/**
 * A row of a glass menu: where it stands, whether it can be chosen and what choosing it does.
 *
 * @property action Chooses the row.
 */
internal class MenuRow(val action: () -> Unit) {

    /** Gets or sets where the row stands, or `null` before it is placed. */
    var coordinates: LayoutCoordinates? = null

    /** Gets or sets a value indicating whether the row can be chosen. */
    var enabled: Boolean = true
}

/**
 * How many of a menu's entries carry a check or a glyph or open a second menu, and how many sections a title, which set where the names stand,
 * how wide the menu is and the order the entries are listed in.
 */
internal class MenuContents {

    /** Gets or sets the number of choices the menu holds. */
    var choices: Int by mutableIntStateOf(0)

    /** Gets or sets the number of rows that carry a glyph. */
    var glyphs: Int by mutableIntStateOf(0)

    /** Gets or sets the number of sections' titles. */
    var titles: Int by mutableIntStateOf(0)

    /** Gets or sets the number of entries that open a second menu. */
    var submenus: Int by mutableIntStateOf(0)
}

/**
 * Follows a finger on the menu: once it slides past the touch slop the menu takes the gesture from its rows, lights
 * the row under the finger, ticks as it reaches another and chooses the row it lifts over. A menu that scrolls leaves
 * the gesture to its scrolling, as a system menu does.
 *
 * @param touch The menu the finger is on.
 * @param haptics The feedback that ticks.
 */
internal suspend fun PointerInputScope.scrubRows(touch: MenuTouch, haptics: HapticFeedback) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (touch.scrolls) return@awaitEachGesture
    var reached = touch.rowAt(down.position)
    try {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
            if (!touch.isScrubbing && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                touch.isScrubbing = true
            }
            if (!change.pressed) {
                if (touch.isScrubbing) {
                    change.consume()
                    touch.rowAt(change.position)?.action?.invoke()
                }
                break
            }
            if (touch.isScrubbing) {
                change.consume()
                val under = touch.rowAt(change.position)
                if (under != null && under !== reached) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    reached = under
                }
                touch.scrubbed = under
            }
        }
    } finally {
        touch.isScrubbing = false
        touch.scrubbed = null
    }
}
