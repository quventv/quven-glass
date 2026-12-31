package tv.quven.glass

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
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

/**
 * Returns the radius of the corners of the screen the caller stands on.
 *
 * @return The radius, in pixels; 0 where the screen is square or Android, before version 12, does not tell.
 */
@Composable
internal fun screenCornerRadius(): Float {
    val view = LocalView.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0f
    return view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
}

/**
 * Returns whether a window [width] by [height] pixels is that of a phone on its side, too low for a sheet at half height or a menu under its card.
 *
 * @param width The window's width, in pixels.
 * @param height The window's height, in pixels.
 * @return `true` for a low window.
 */
internal fun Density.isLowWindow(width: Float, height: Float): Boolean = width > height && height < LowWindow.toPx()

private val TabletWindowSide = 600.dp

// Android calls a window lower than this compact, as every phone's on its side is.
private val LowWindow = 480.dp
