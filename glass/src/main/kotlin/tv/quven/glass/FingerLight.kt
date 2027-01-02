package tv.quven.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.exp

/** The rise of a press's light from the moment its finger lands. */
internal val LightRise: TweenSpec<Float> = tween(60, easing = LinearEasing)

/** The fall of a press's light once its finger lifts, half gone in 140 ms. */
internal val LightFade: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 150f)

/**
 * The light that gathers on glass where it is pressed, at once under a finger or in the middle for a key, and once the press ends spreads as it dies
 * away, as on Apple's interactive glass.
 *
 * @param widensAsDrawn Whether the light of a finger drawn along spreads wider, as much dimmer under it as it
 * covers more and brighter over the rest of the glass, as on Apple's tab bar.
 */
@Stable
internal class FingerLight(private val widensAsDrawn: Boolean = false) {

    private val glow = TimedValue(0f)
    private val widening = TimedValue(0f)
    private var at by mutableStateOf(Offset.Zero)
    private var isLit = false
    private var isSpreading by mutableStateOf(false)
    private var scope: CoroutineScope? = null
    private var presses: Job? = null
    private var turning: Job? = null
    private var drawing: Job? = null

    /** Gets the finger that gathers the light. */
    val finger: FingerTouch = FingerTouch()

    /**
     * Follows the presses of [source], replacing any source followed before. A finger is followed closer than its press tells: see
     * [FingerNode]. Glass that takes the light over from other glass, or comes back to the screen, sees its motion through.
     *
     * @param scope The scope the light gathers and fades in.
     * @param source The source of the presses, or `null` to follow none.
     */
    fun follow(scope: CoroutineScope, source: InteractionSource?) {
        val takesOver = this.scope !== scope
        this.scope = scope
        // The motion under way ends with the glass that began it.
        if (takesOver) turn { if (isLit) light() else leave() }
        presses?.cancel()
        presses = source?.let {
            scope.launch {
                it.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> if (!isLit) gather(interaction.pressPosition)
                        is PressInteraction.Release, is PressInteraction.Cancel -> fade()
                    }
                }
            }
        }
    }

    /**
     * Moves the light to a point, or glides it there while it is lit.
     *
     * @param point Where the glass is pressed, in pixels in its own coordinates.
     * @param uptimeMillis When the finger landed there, on the clock of the frames, or `null` for a key.
     */
    fun gather(point: Offset, uptimeMillis: Long? = null) {
        at = point
        if (isLit) return
        isLit = true
        drawing?.cancel()
        drawing = null
        uptimeMillis?.let(finger::land)
        turn { light(uptimeMillis) }
    }

    /** Widens the light as the finger that gathered it is drawn along, until another gathers it. */
    fun draw() {
        if (!widensAsDrawn || !isLit || drawing != null) return
        drawing = scope?.launch { widening.animateTo(1f, Widening) }
    }

    /**
     * Lets the light die away; a tap that ends before it has gathered still lights it whole first.
     *
     * @param uptimeMillis When the finger lifted, on the clock of the frames, or `null` for a key or a finger that went elsewhere.
     */
    fun fade(uptimeMillis: Long? = null) {
        if (!isLit) return
        isLit = false
        finger.leave(uptimeMillis)
        turn {
            if (glow.value < 1f) light()
            leave(uptimeMillis)
        }
    }

    /** Puts the light out with the panel it lies on, whether it has gathered or not. */
    fun extinguish() {
        isLit = false
        turn { glow.animateTo(0f, Extinction) }
    }

    /**
     * Stops following presses, and forgets the one under way, unless other glass has taken the light over: where one replaces another on the screen,
     * the former may leave after the latter has come.
     *
     * @param scope The scope the glass that leaves followed in.
     */
    fun stop(scope: CoroutineScope) {
        if (this.scope !== scope) return
        isLit = false
        presses?.cancel()
        turning?.cancel()
        drawing?.cancel()
    }

    /**
     * Returns the light as a surface draws it.
     *
     * @param origin Where the surface stands in what draws it, in pixels.
     * @param style The surface's material.
     * @param size The surface's size, in pixels.
     * @param density The density it is measured in.
     * @return The light, or none while the glass is not pressed.
     */
    fun over(origin: Offset, style: QuvenGlassStyle, size: Size, density: Density): TouchLight = with(density) {
        if (glow.value <= 0f) return TouchLight.None
        val area = size.toDpSize()
        val spread = if (isSpreading) 1f + Spread * (1f - glow.value) else 1f
        val widened = 1f + Widened * widening.value
        val shine = style.shineOn(area) * glow.value
        // What the finger's own place loses, the whole glass gains.
        val drawn = (shine * (1f / (widened * widened))).copy(everywhere = shine.everywhere * widened)
        TouchLight(at + origin, style.shineReachOn(area).toPx() * spread * widened, drawn)
    }

    // A light caught as it leaves draws in again.
    private suspend fun light(since: Long? = null) {
        if (glow.value == 0f) isSpreading = false
        if (drawing == null) widening.snapTo(0f)
        glow.animateTo(1f, LightRise, since)
        isSpreading = false
    }

    private suspend fun leave(since: Long? = null) {
        isSpreading = true
        glow.animateTo(0f, LightFade, since)
    }

    private fun turn(motion: suspend () -> Unit) {
        turning?.cancel()
        turning = scope?.launch { motion() }
    }

    private companion object {
        // It falls by the same share in every moment.
        val Extinction = tween<Float>(ExtinctionMillis, delayMillis = 8, easing = { 1f - exp(-it * ExtinctionMillis / ThirdLeftMillis) })
        const val ExtinctionMillis = 220
        const val ThirdLeftMillis = 37f

        // How many times its reach the light gains as it goes.
        const val Spread = 4f

        // How many times its reach it gains as it is drawn.
        const val Widened = 0.35f
        val Widening = tween<Float>(110, easing = LinearEasing)
    }
}

/**
 * Makes [light] follow the first finger on this node, without consuming the touch.
 *
 * @param light The light.
 * @return The decorated modifier.
 */
internal fun Modifier.lightsUnderFinger(light: FingerLight): Modifier = this then FingerElement(light)

private data class FingerElement(val light: FingerLight) : ModifierNodeElement<FingerCarrier>() {
    override fun create(): FingerCarrier = FingerCarrier(light)

    override fun update(node: FingerCarrier) = node.carry(light)

    override fun InspectorInfo.inspectableProperties() {
        name = "lightsUnderFinger"
    }
}

/**
 * Keeps a light that several pieces of glass draw, for as long as what the finger touches stands: a piece that comes or goes while a panel opens
 * takes nothing of it away.
 *
 * @param light The light.
 */
private class FingerCarrier(private var light: FingerLight) : DelegatingNode() {
    private val finger = delegate(FingerNode(light))

    override fun onAttach() = light.follow(coroutineScope, source = null)

    override fun onDetach() = light.stop(coroutineScope)

    fun carry(other: FingerLight) {
        if (other === light) return
        light.stop(coroutineScope)
        light = other
        finger.light = other
        other.follow(coroutineScope, source = null)
    }
}

/**
 * Represents the node that makes a [FingerLight] follow the first finger on a surface.
 *
 * @property light The light.
 */
internal class FingerNode(var light: FingerLight) : Modifier.Node(), PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var landed = Offset.Zero

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Initial) return
        val change = pointerEvent.changes.firstOrNull() ?: return
        val lands = change.changedToDownIgnoreConsumed()
        if (lands) landed = change.position
        if (!change.pressed && !lands) return light.fade(change.uptimeMillis)
        light.gather(change.position, change.uptimeMillis)
        if ((change.position - landed).getDistance() > currentValueOf(LocalViewConfiguration).touchSlop) light.draw()
    }

    override fun onCancelPointerInput() = light.fade()
}
