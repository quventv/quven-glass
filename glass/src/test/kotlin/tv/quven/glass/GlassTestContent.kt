package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.Density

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
 * @param content The content.
 */
internal fun ComposeContentTestRule.setMenuContent(metrics: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics.Tablet, content: @Composable BoxScope.() -> Unit) {
    val host = QuvenGlassMenuHostState()
    setGlassContent(LocalQuvenGlassMenuHost provides host) {
        Box(Modifier.fillMaxSize()) {
            content()
            QuvenGlassMenuHost(host, backdrop = null, metrics = metrics)
        }
    }
}
