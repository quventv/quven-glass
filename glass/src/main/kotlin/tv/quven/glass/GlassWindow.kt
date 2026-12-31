package tv.quven.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * Returns whether a window [width] by [height] pixels is a tablet's, at least 600 dp each way, where Apple lays its
 * controls out as on an iPad.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @return `true` for a tablet's window.
 */
internal fun Density.isTabletWindow(width: Float, height: Float): Boolean = minOf(width, height) >= TabletWindowSide.toPx()

/**
 * Returns whether the window the caller stands in is a tablet's.
 *
 * @return `true` for a tablet's window.
 */
@Composable
internal fun standsInTabletWindow(): Boolean {
    val window = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { isTabletWindow(window.width.toFloat(), window.height.toFloat()) }
}

private val TabletWindowSide = 600.dp
