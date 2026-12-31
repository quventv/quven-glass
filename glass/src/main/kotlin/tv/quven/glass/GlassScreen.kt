package tv.quven.glass

import android.content.res.Configuration
import androidx.compose.runtime.Immutable

/**
 * The screen glass is drawn on, which Apple's glass follows in two things.
 *
 * @property isOnItsSide Whether it is wider than it is tall: the colours of a lens part along the axes of the panel, whichever way up the window
 * stands.
 * @property isTablet Whether it is a tablet's: an iPad lights the rims of its glass less than an iPhone.
 */
@Immutable
internal data class GlassScreen(val isOnItsSide: Boolean = false, val isTablet: Boolean = false) {

    /** Gets how much of the light of a rim the screen shows. */
    val rimShare: Float
        get() = if (isTablet) TabletRimShare else 1f

    companion object {
        // From this width of its shorter side on, Android calls a device a tablet.
        private const val TabletWidth = 600

        // Read on 56 pieces of glass of an iPad against the same on an iPhone, the middle of all.
        private const val TabletRimShare = 0.72f

        /**
         * Returns the screen of a configuration.
         *
         * @param configuration The configuration.
         * @return The screen.
         */
        fun of(configuration: Configuration): GlassScreen =
            GlassScreen(isOnItsSide = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE, isTablet = configuration.smallestScreenWidthDp >= TabletWidth)
    }
}
