package tv.quven.glass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * What a press adds to the colours glass shows: about the finger, shares of them and light of its own, and light over the whole surface.
 *
 * @property saturation The share added of what parts each colour from its own luminance.
 * @property gain The share added of its luminance.
 * @property light The light added about the finger, from 0 to 1.
 * @property everywhere The light added over the whole surface, from 0 to 1.
 */
internal data class PressShine(val saturation: Float, val gain: Float, val light: Float, val everywhere: Float) {

    /**
     * Returns a part of this shine.
     *
     * @param share The part, from 0 to 1.
     * @return The shine.
     */
    operator fun times(share: Float): PressShine = PressShine(saturation * share, gain * share, light * share, everywhere * share)

    companion object {
        /** Gets the shine of glass no press lights. */
        val None: PressShine = PressShine(0f, 0f, 0f, 0f)
    }
}

/**
 * Returns how glass of this material shines under a press, by its size. A piece no longer than a control takes the whole of the material's light;
 * a longer one takes less of it and gains a little everywhere, as a tab bar does; a panel takes less still. Read on an iPhone with iOS 27: on
 * thirteen buttons, five pieces of interactive glass, a toolbar's group and a tab bar, over up to ten flat colours, within 2 levels of 255 on
 * the controls and the bar.
 *
 * @param size The glass's size.
 * @return The shine.
 */
internal fun QuvenGlassStyle.shineOn(size: DpSize): PressShine {
    // A material whose colours do not brighten only adds its light.
    val colour = if (touchGlow > 0f) touchGlow * touchSaturation - 1f else 0f
    val luminance = if (touchGlow > 0f) touchGlow - 1f else 0f
    if (!size.isLong) return PressShine(colour, luminance, touchLight, everywhere = 0f)
    val panel = size.panelShare
    return PressShine(colour * LongSaturation, luminance * LongGain, light = 0f, everywhere = LongEverywhere * (1f - panel)) * lerp(1f, PanelShine, panel)
}

/**
 * Returns how far the light about the finger reaches on glass of this material, by its size, as a Gaussian's standard deviation.
 *
 * @param size The glass's size.
 * @return The distance.
 */
internal fun QuvenGlassStyle.shineReachOn(size: DpSize): Dp =
    touchLightSpread * (if (size.isLong) lerp(LongReach, PanelReach, size.panelShare) else 1f)

private val DpSize.isLong: Boolean get() = maxOf(width, height) > ControlLength

private val DpSize.panelShare: Float get() = smoothstep(BarThickness.value, PanelThickness.value, minOf(width, height).value)

/** The length up to which glass lights as a control: a button 102 long does, one 114 long no longer. */
private val ControlLength = 108.dp

// The shorter side of glass that lights as a bar, and of glass that lights as a panel.
private val BarThickness = 62.dp
private val PanelThickness = 110.dp

private const val LongSaturation = 0.21f
private const val LongGain = 0.281f
private const val LongEverywhere = 0.05f
private const val LongReach = 0.9f
private const val PanelShine = 0.75f
private const val PanelReach = 1.56f
