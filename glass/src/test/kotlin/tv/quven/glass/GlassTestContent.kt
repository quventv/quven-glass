package tv.quven.glass

import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.core.graphics.createBitmap

/**
 * Shows [content] at a pixel to a dp, so a length reads the same in both.
 *
 * @param values What else the content is given.
 * @param content The content.
 */
internal fun ComposeContentTestRule.setGlassContent(vararg values: ProvidedValue<*>, content: @Composable () -> Unit) =
    setContent { CompositionLocalProvider(LocalDensity provides Density(1f), *values) { content() } }

/**
 * Shows [content] under a host for the menus it opens, both as large as the window.
 *
 * @param metrics The menus' layout.
 * @param backdrop The backdrop the menus stand over, or `null` to draw the static material.
 * @param content The content.
 */
internal fun ComposeContentTestRule.setMenuContent(
    metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Tablet,
    backdrop: QuvenGlassBackdrop? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val host = QuvenGlassMenuHostState()
    setGlassContent(LocalQuvenGlassMenuHost provides host) {
        Box(Modifier.fillMaxSize()) {
            content()
            QuvenGlassMenuHost(host, backdrop = backdrop, metrics = metrics)
        }
    }
}

/**
 * Changes what a composition reads while its clock stands still, and tells it so, as the system does on a device.
 *
 * @param change The change.
 */
internal fun ComposeContentTestRule.change(change: () -> Unit) = runOnUiThread {
    change()
    Snapshot.sendApplyNotifications()
}

/**
 * Returns how the words of a node are laid out.
 *
 * @param text The words.
 * @return Their layout.
 */
internal fun ComposeContentTestRule.layoutOf(text: String): TextLayoutResult {
    val layouts = mutableListOf<TextLayoutResult>()
    onNodeWithText(text, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
    return layouts.single()
}

/**
 * Returns the colour of a point of a node, drawn in software.
 *
 * @param tag The node's tag.
 * @param x How far right of the node's left edge the point stands, in pixels.
 * @param y How far below its top edge.
 * @return The colour.
 */
internal fun ComposeContentTestRule.colourAt(tag: String, x: Int, y: Int): Color {
    val node = onNodeWithTag(tag).fetchSemanticsNode()
    val at = node.boundsInRoot.topLeft
    val view = (node.root as ViewRootForTest).view
    return runOnUiThread {
        val frame = createBitmap(view.width, view.height)
        view.draw(Canvas(frame))
        Color(frame.getPixel(at.x.toInt() + x, at.y.toInt() + y))
    }
}
