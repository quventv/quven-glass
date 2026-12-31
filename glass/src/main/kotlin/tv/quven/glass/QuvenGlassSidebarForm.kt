package tv.quven.glass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How a sidebar stands at the start of its parent, and where a split view's detail stands beside it. */
@Immutable
public sealed class QuvenGlassSidebarForm {

    /** Gets the room between the sidebar and its parent's edges. */
    internal abstract val inset: Dp

    /** Gets the sidebar's outline. */
    internal abstract val shape: Shape

    /** Gets a value indicating whether the glass goes on under the window's insets, its content alone keeping clear of them. */
    internal abstract val coversInsets: Boolean

    /**
     * Returns the sidebar's material.
     *
     * @param style The material the application gives it.
     * @return The material.
     */
    internal abstract fun materialOf(style: QuvenGlassStyle): QuvenGlassStyle

    /**
     * Returns where the detail starts.
     *
     * @param covered How much of the parent's start the sidebar covers, in pixels.
     * @return The detail's start, in pixels.
     */
    internal abstract fun detailStart(covered: Int): Int

    /** A pane of glass floating inset from its parent's edges, the detail beside it, as on iPadOS 26. */
    public data object Floating : QuvenGlassSidebarForm() {
        internal override val inset: Dp get() = 10.dp
        internal override val shape: Shape = RoundedCornerShape(24.dp)
        internal override val coversInsets: Boolean get() = false
        internal override fun materialOf(style: QuvenGlassStyle): QuvenGlassStyle = style.forSidebars()
        internal override fun detailStart(covered: Int): Int = covered
    }

    /**
     * A band of dark glass flush with its parent's start, top and bottom edges, as on iPadOS 27. The detail fills the parent and passes under
     * it: keep what has to be read past [QuvenGlassSplitScope.sidebarCover].
     */
    public data object Docked : QuvenGlassSidebarForm() {
        internal override val inset: Dp get() = 0.dp
        internal override val shape: Shape get() = RectangleShape
        internal override val coversInsets: Boolean get() = true
        internal override fun materialOf(style: QuvenGlassStyle): QuvenGlassStyle = style.forDockedSidebars()
        internal override fun detailStart(covered: Int): Int = 0
    }
}
