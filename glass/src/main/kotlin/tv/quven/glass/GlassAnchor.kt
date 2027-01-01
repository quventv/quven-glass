package tv.quven.glass

import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch

/**
 * Tells the glass inside a control which opening the control belongs to, and the opening when a finger is on its control.
 *
 * @property state The opening.
 */
internal data class GlassAnchorElement(val state: QuvenGlassMorphState) : ModifierNodeElement<GlassAnchorNode>() {
    override fun create(): GlassAnchorNode = GlassAnchorNode(state)

    override fun update(node: GlassAnchorNode) {
        node.follow(state)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenGlassAnchor"
        properties["state"] = state
    }
}

/**
 * The control an opening belongs to. It watches the finger without taking it from the control.
 *
 * @param state The opening.
 */
internal class GlassAnchorNode(state: QuvenGlassMorphState) : Modifier.Node(), TraversableNode, PointerInputModifierNode {
    override val traverseKey: Any = Key

    /** Gets the opening. */
    var state: QuvenGlassMorphState = state
        private set

    /**
     * Sets the opening this node belongs to.
     *
     * @param state The opening.
     */
    fun follow(state: QuvenGlassMorphState) {
        if (this.state === state) return
        leave()
        this.state.press.stop(coroutineScope)
        this.state = state
        state.press.follow(coroutineScope, source = null)
    }

    override fun onAttach() = state.press.follow(coroutineScope, source = null)

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Initial) return
        val change = pointerEvent.changes.firstOrNull() ?: return
        when {
            change.changedToDownIgnoreConsumed() -> {
                state.touch.land(coroutineScope)
                state.press.gather(change.position, change.uptimeMillis)
            }
            change.changedToUpIgnoreConsumed() -> {
                state.touch.lift(coroutineScope, change.uptimeMillis)
                state.press.fade(change.uptimeMillis)
            }
        }
    }

    override fun onCancelPointerInput() = leave()

    override fun onDetach() {
        state.touch.leave()
        state.press.stop(coroutineScope)
    }

    private fun leave() {
        state.touch.leave()
        state.press.fade()
    }

    // The marked control and what lies under it both receive the press.
    override fun sharePointerInputWithSiblings(): Boolean = true

    companion object Key
}

/**
 * Returns a value indicating whether the control this glass belongs to has had its press answered by a panel beside it.
 *
 * @return `true` while such a panel shows; otherwise, `false`.
 */
internal fun DelegatableNode.isAnsweredByAPanel(): Boolean = openingOfControl()?.isAnswered == true

// The opening the control around this node belongs to.
private fun DelegatableNode.openingOfControl(): QuvenGlassMorphState? = (findNearestAncestor(GlassAnchorNode.Key) as? GlassAnchorNode)?.state

/**
 * Makes [press] let go for as long as a panel opens, or shows, beside the control this node belongs to.
 *
 * @param press The control's press.
 * @return The decorated modifier.
 */
internal fun Modifier.letsGoForItsPanel(press: GlassPress): Modifier = this then LetGoElement(press)

private data class LetGoElement(val press: GlassPress) : ModifierNodeElement<LetGoNode>() {
    override fun create(): LetGoNode = LetGoNode(press)

    override fun update(node: LetGoNode) {
        node.take(press)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "letsGoForItsPanel"
    }
}

private class LetGoNode(private var press: GlassPress) : Modifier.Node() {
    override fun onAttach() {
        coroutineScope.launch { snapshotFlow { openingOfControl()?.isUnderWay == true }.collect { press.isLetGo = it } }
    }

    override fun onDetach() {
        press.isLetGo = false
    }

    fun take(next: GlassPress) {
        if (next === press) return
        next.isLetGo = press.isLetGo
        press.isLetGo = false
        press = next
    }
}
