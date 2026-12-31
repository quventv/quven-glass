package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

/**
 * The glass a panel that opens is made of, and how it moves.
 *
 * @property style The material.
 * @property cornerRadius The radius of the open panel's corners.
 * @property backdrop The backdrop it stands over, or `null` to draw the static material.
 * @property reduceMotion Whether motion is reduced.
 */
@Immutable
internal class PanelGlass(val style: QuvenGlassStyle, val cornerRadius: Dp, val backdrop: QuvenGlassBackdrop?, val reduceMotion: Boolean) {

    /**
     * Returns this glass over another backdrop.
     *
     * @param backdrop The backdrop.
     * @return The glass.
     */
    fun over(backdrop: QuvenGlassBackdrop?): PanelGlass = PanelGlass(style, cornerRadius, backdrop, reduceMotion)

    /**
     * Returns this glass with other corners.
     *
     * @param cornerRadius The radius of the open panel's corners.
     * @return The glass.
     */
    fun rounded(cornerRadius: Dp): PanelGlass = PanelGlass(style, cornerRadius, backdrop, reduceMotion)
}
