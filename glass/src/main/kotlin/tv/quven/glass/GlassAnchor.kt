package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.platform.InspectorInfo

/**
 * Tells the glass inside a control which opening the control belongs to.
 *
 * @property state The opening.
 */
internal data class GlassAnchorElement(val state: QuvenGlassMorphState) : ModifierNodeElement<GlassAnchorNode>() {
    override fun create(): GlassAnchorNode = GlassAnchorNode(state)

    override fun update(node: GlassAnchorNode) {
        node.state = state
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenGlassAnchor"
        properties["state"] = state
    }
}

/**
 * The control an opening belongs to.
 *
 * @property state The opening.
 */
internal class GlassAnchorNode(var state: QuvenGlassMorphState) : Modifier.Node(), TraversableNode {
    override val traverseKey: Any = Key

    companion object Key
}

/**
 * Returns a value indicating whether the control this glass belongs to has had its press answered by a panel beside it.
 *
 * @return `true` while such a panel shows; otherwise, `false`.
 */
internal fun DelegatableNode.isAnsweredByAPanel(): Boolean = (findNearestAncestor(GlassAnchorNode.Key) as? GlassAnchorNode)?.state?.isAnswered == true
