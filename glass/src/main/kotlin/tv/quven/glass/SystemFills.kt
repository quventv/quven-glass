package tv.quven.glass

import androidx.compose.ui.graphics.Color

/**
 * The see-through fills and inks Apple's controls share in the dark appearance, so a control takes on what it stands over; read
 * from the same controls over black, white and colour.
 */
internal object SystemFills {

    /** Gets the fill of a control's track, as a segmented control's or a gauge's. */
    val Track: Color = Color(red = 118, green = 118, blue = 128, alpha = 61)

    /** Gets the fainter fill of a stepper. */
    val Faint: Color = label(0.08f)

    /** Gets the fill of the part of a progress bar still to go. */
    val Remainder: Color = Track.copy(alpha = 0.36f)

    /** Gets the ink of a placeholder and of a line between two parts of a control. */
    val Quiet: Color = label(0.3f)

    /** Gets the fill of a prominent button that answers nothing, over its glass. */
    val Disabled: Color = Color(0xFF9A9A9A).copy(alpha = 0.2f)

    // The system's label colour, which its fainter fills are made of.
    private fun label(alpha: Float) = Color(red = 235, green = 235, blue = 245).copy(alpha = alpha)
}
