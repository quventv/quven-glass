package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Describes the colour of the light at the rim of glass: a bright line at its edge with a sheen inside it, and the dark line just outside.
 * How strong they are is [QuvenGlassStyle.specular].
 *
 * @property mirrors How much of the bright line is a mirror of the page outside the glass, from 0, light in the colours of what the glass bends, to 1.
 * @property vivid How far the light takes the colours it shows, 0 being white light.
 * @property spares How far the light holds back where the glass is bright already, from 0 to 1.
 * @property bites How much more of a bright page the dark line takes.
 * @property evens How far the light keeps one strength whatever it shows, from 0, brighter where the glass is, to 1, only its hue following;
 * as far as it mirrors unless asked otherwise.
 * @property rings How much of the dark line goes on where the edge faces the light, from 0, none, to 1, a line as dark all round.
 * @property shines How strong the bright line and its sheen are for the strength the style gives the rim, 1 as on glass at rest; the dark line
 * keeps its own.
 * @property onTablet How strong they are on a tablet, as a share of what they are on a phone.
 * @property below How strong the light from below is, as a share of the one from above, the two being alike on glass with nothing over it.
 */
@Immutable
public data class QuvenGlassRim(
    val mirrors: Float,
    val vivid: Float,
    val spares: Float,
    val bites: Float,
    val evens: Float = mirrors,
    val rings: Float = 0f,
    val shines: Float = 1f,
    val onTablet: Float = TabletShare,
    val below: Float = 1f,
) {
    /**
     * Returns how wide the dark line outside the edge is: that of a held lens, which goes on all round it, as wide as the screen has it.
     *
     * @param screen The screen it is drawn on.
     * @return The width.
     */
    internal fun lineOn(screen: GlassScreen): Dp = if (rings == 0f) Line else screen.ring

    /**
     * Returns how far outside the edge the middle of what the rim mirrors lies: a fifth of the glass's shorter side, and no nearer than on small glass.
     *
     * @param shorterSide The glass's shorter side, in pixels.
     * @param density The density the distance is read at.
     * @return The distance in pixels, 0 for a rim that mirrors nothing.
     */
    internal fun outlook(shorterSide: Float, density: Density): Float =
        if (mirrors == 0f) 0f else with(density) { max(LeastOutlook.toPx(), OutlookShare * shorterSide) }

    /**
     * Returns how strong the bright line and its sheen are on a screen.
     *
     * @param screen The screen it is drawn on.
     * @return Their strength, 1 as on glass at rest on a phone.
     */
    internal fun shinesOn(screen: GlassScreen): Float = if (screen.isTablet) shines * onTablet else shines

    public companion object {
        // Read on an iPad against the same pages on an iPhone.
        private const val TabletShare = 0.78f

        private val LeastOutlook = 11.2.dp
        private const val OutlookShare = 0.2f

        private val Line = 0.5.dp

        /** Gets the rim of frosted glass, which mirrors the page outside it, measured on an iPhone with iOS 27. */
        public val Frosted: QuvenGlassRim = QuvenGlassRim(mirrors = 1f, vivid = 2.07f, spares = 0f, bites = 0.7f)

        /** Gets the rim of clear glass, which heightens what the glass bends, measured on an iPhone with iOS 27. */
        public val Clear: QuvenGlassRim = QuvenGlassRim(mirrors = 0f, vivid = 1.36f, spares = 1f, bites = 0f)

        /** Gets a rim of white light. */
        public val White: QuvenGlassRim = QuvenGlassRim(mirrors = 0f, vivid = 0f, spares = 0f, bites = 0f)
    }
}

/** How far what a rim mirrors goes, as a share of the distance of its middle, [QuvenGlassRim.outlook]. */
internal const val MirrorFurthest = 1.5f

// How many places between the nearest and the furthest the program reads for it, all alike.
internal const val MirrorLooks = 8
