package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Draws Apple's page control: a capsule of dots, the current page's in white, which a tap moves one page towards the side
 * tapped and a drag scrubs through.
 *
 * @param count The number of pages.
 * @param current The page shown, from 0.
 * @param onSelect Invoked with the page asked for.
 * @param modifier Modifier applied to the control.
 * @param containerColor The capsule's colour, or [Color.Unspecified] for the blurred material the system draws.
 * @param backdrop The backdrop the material blurs, or `null` for a plain capsule.
 */
@Composable
public fun QuvenGlassPageControl(
    count: Int,
    current: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
) {
    if (count <= 0) return
    val select by rememberUpdatedState(onSelect)
    val at by rememberUpdatedState(current)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier
            .height(ContainerHeight)
            .then(
                if (containerColor.isUnspecified && backdrop != null) {
                    Modifier.quvenLiquidGlass(backdrop, ContainerMaterial, CircleShape)
                } else {
                    Modifier.clip(CircleShape).background(containerColor.takeOrElse { PageControlContainer })
                },
            )
            .progressSemantics(current.toFloat(), 0f..(count - 1).coerceAtLeast(1).toFloat(), (count - 2).coerceAtLeast(0))
            // A screen reader turns the pages as it moves a slider.
            .semantics {
                setProgress { asked ->
                    val page = asked.roundToInt().coerceIn(0, count - 1)
                    if (page != at) select(page)
                    true
                }
            }
            .pointerInput(count, rtl) {
                detectTapGestures { tap ->
                    val forward = (tap.x > size.width / 2f) != rtl
                    select((at + if (forward) 1 else -1).coerceIn(0, count - 1))
                }
            }
            .pointerInput(count, rtl) {
                detectHorizontalDragGestures { change, _ ->
                    val share = (change.position.x / size.width).coerceIn(0f, 0.999f)
                    val page = (share * count).toInt()
                    select(if (rtl) count - 1 - page else page)
                }
            }
            .padding(horizontal = ContainerInset),
        horizontalArrangement = Arrangement.spacedBy(DotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { page ->
            Box(Modifier.size(DotSize).clip(CircleShape).background(if (page == current) Color.White else DotColor))
        }
    }
}

private val ContainerHeight = 25.67.dp
private val ContainerInset = 15.15.dp
private val DotSize = 7.33.dp
private val DotGap = 10.33.dp
private val PageControlContainer = Color(red = 49, green = 49, blue = 49).copy(alpha = 0.63f)

/** What the system draws under the dots: no glass but what lies within its own bounds, blurred and held low, without a rim, a lens or a shadow. */
private val ContainerMaterial: QuvenGlassStyle = QuvenGlassTone(lift = 0.124f, depth = 0f, gain = 0.348f, saturation = 0.585f).let { tone ->
    QuvenGlassStyle(
        ground = PageControlContainer,
        trackTop = Color.Transparent,
        trackBottom = Color.Transparent,
        rimTop = Color.Transparent,
        rimBottom = Color.Transparent,
        thinTone = tone,
        thickTone = tone,
        largeTone = tone,
        lens = QuvenGlassLens(reach = 0.dp),
        specular = 0f,
        shadow = Color.Transparent,
            blursWithin = true,
    ).withBlur(32.dp)
}
private val DotColor = Color.White.copy(alpha = 0.25f)
