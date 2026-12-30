package tv.quven.glass

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * Opens a popover out of the control [state] marks with [quvenGlassAnchor], in the [QuvenGlassMenuHost] the screen
 * provides through [LocalQuvenGlassMenuHost], as Apple's popovers open since iOS 27: a panel of
 * [content] grows, whole, out of the edge of the control it points at, above or below it and centred on it, and shrinks back there
 * on close.
 * The control stays where it stands; a press elsewhere or Back invokes [onDismissRequest].
 *
 * @param state The opening, whose control the popover points at.
 * @param expanded Whether the popover is open.
 * @param onDismissRequest Invoked when the viewer closes the popover.
 * @param modifier Modifier applied to the popover's panel, such as its padding.
 * @param content The popover's panel.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the popover.
 */
@Composable
public fun QuvenGlassPopover(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    PresentOpening(remember(state) { PopoverOpening(state) }, expanded, onDismissRequest, modifier, Modifier, PopoverPlacement, content)
}

/** A panel of its own that points at the control it belongs to, which stays where it stands. */
private class PopoverOpening(morph: QuvenGlassMorphState) : GlassOpening(morph) {

    @Composable
    override fun Draw(stage: OpeningStage) {
        val look = stage.look
        val control = stage.controlOf(morph)
        ArrivingPanel(
            state = morph,
            expanded = expanded,
            origin = with(LocalDensity.current) { PointedOrigin(control.center.x, whenAbove = control.top, whenBelow = control.bottom, this) },
            anchor = control,
            placement = placement.heldBetween(stage.roomTop, stage.roomBottom),
            modifier = Modifier.fillMaxSize(),
            style = look.style,
            cornerRadius = look.metrics.cornerRadius,
            backdrop = look.backdrop,
            reduceMotion = look.reduceMotion,
        ) {
            Column(stage.panel.heightIn(max = stage.panelHeight()), content = content)
        }
    }
}

/**
 * The origin of a panel that points at something: the tip of its point, which the whole panel grows out of.
 *
 * @param x Where the tip stands across.
 * @param whenAbove Where it stands when the panel is above it, in pixels.
 * @param whenBelow Where it stands when the panel is below it, in pixels.
 * @param density The density the point is measured in.
 */
internal class PointedOrigin(private val x: Float, private val whenAbove: Float, private val whenBelow: Float, density: Density) : GlassOrigin {
    private val halfBase = with(density) { PointBase.toPx() } / 2f
    private val root = with(density) { PointRoot.toPx() }

    override val motion: ArrivalMotion get() = PopoverMotion

    override fun seed(open: Rect): Rect = Rect(tip(open), Size.Zero)

    override fun point(open: Rect): PanelPoint {
        val tip = tip(open)
        return if (isAbove(open)) PanelPoint(Rect(tip.x - halfBase, open.bottom - root, tip.x + halfBase, tip.y), wedge = 1f)
        else PanelPoint(Rect(tip.x - halfBase, tip.y, tip.x + halfBase, open.top + root), wedge = -1f)
    }

    private fun isAbove(open: Rect): Boolean = open.center.y < (whenAbove + whenBelow) / 2f

    private fun tip(open: Rect): Offset = Offset(x, if (isAbove(open)) whenAbove else whenBelow)

    private companion object {
        /** The width of the point where it meets the panel, and how far it reaches inside it. */
        val PointBase = 26.dp
        val PointRoot = 9.dp

        // Read on an iPhone with iOS 27, whose popover keeps to this spring within three thousandths of its way.
        val PopoverMotion = ArrivalMotion(spring(dampingRatio = 0.81f, stiffness = 340f))
    }
}

/** The room between a popover's panel and its control, which its point spans. */
internal val PopoverGap = 13.dp

/** Where a popover stands: beyond its control on the side with more room, centred on it. */
private val PopoverPlacement = QuvenGlassMorphPlacement.aboveOrBelowCentred(gap = PopoverGap, edge = MenuEdge)
