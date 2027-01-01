package tv.quven.glass

import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutDirection
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Draws Liquid Glass of [style] under this node's content: the [backdrop] seen through glass of [shape] that folds it
 * towards the rim, blurs it, parts its colours along the rim, tones it and catches the light on its rim. A press on
 * [interactionSource] swells the glass on a spring; where the material adapts, thin glass over a bright backdrop turns
 * light, as [appearance] tells the content.
 *
 * Inside a [QuvenGlassContainer] standing over the same backdrop, the container draws this surface, joined with its
 * neighbours. Without a backdrop, or below Android 13, the node draws [quvenGlassTrack].
 *
 * @param backdrop The backdrop to stand over, or `null` to draw the static material.
 * @param style The material.
 * @param shape The glass's shape; a shape outlined by a path draws the static material.
 * @param interactionSource The source of the presses that swell the glass, or `null` for a glass that never swells.
 * @param reduceMotion Whether motion is reduced, which turns the swelling spring into a short fade.
 * @param appearance The appearance the glass reports to its content, or `null` where the content does not read it.
 * @return The decorated modifier.
 */
public fun Modifier.quvenLiquidGlass(
    backdrop: QuvenGlassBackdrop?,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    shape: Shape = CircleShape,
    interactionSource: InteractionSource? = null,
    reduceMotion: Boolean = false,
    appearance: QuvenGlassAppearance? = null,
): Modifier = liquidGlass(backdrop, style, shape, interactionSource, reduceMotion, appearance = appearance)

/**
 * Draws Liquid Glass as [quvenLiquidGlass] does, swollen by [lift] as well as by its presses and carrying [pill].
 *
 * @param backdrop The backdrop to stand over, or `null` to draw the static material.
 * @param style The material.
 * @param shape The glass's shape.
 * @param interactionSource The source of the presses that swell the glass, or `null` for none.
 * @param reduceMotion Whether motion is reduced.
 * @param lift Reads how far the surface is lifted beyond its own presses, or `null` for never.
 * @param pill Reads the pill inside the surface, or `null` for none.
 * @param appearance The appearance the glass reports to its content, or `null` for none.
 * @param adapts Whether thin glass turns light over a bright backdrop; `false` for glass that is never thin for long.
 * @param glow Reads how brightly the surface lights under the finger, or `null` to light it as far as it is lifted.
 * @param finger The light of a finger the surface's parent follows with [lightsUnderFinger], where something over the surface takes the touch,
 * or `null` for a surface that follows its own.
 * @param shown Turns the material into what the surface shows of it at this frame, or `null` for the whole of it.
 * @param restSide Reads the shorter side, in pixels, the surface's edge and blur are made for, or `null` for its own.
 * @return The decorated modifier.
 */
internal fun Modifier.liquidGlass(
    backdrop: QuvenGlassBackdrop?,
    style: QuvenGlassStyle,
    shape: Shape,
    interactionSource: InteractionSource? = null,
    reduceMotion: Boolean = false,
    lift: GlassLiftSource? = null,
    pill: GlassPillSource? = null,
    appearance: QuvenGlassAppearance? = null,
    adapts: Boolean = true,
    glow: GlassLiftSource? = null,
    finger: FingerLight? = null,
    shown: ((QuvenGlassStyle) -> QuvenGlassStyle)? = null,
    restSide: (() -> Float)? = null,
): Modifier =
    if (backdrop == null || !QuvenGlass.isLiquidSupported) {
        quvenGlassTrack(style, shape)
    } else {
        this then LiquidGlassElement(backdrop, style, shape, interactionSource, reduceMotion, lift, pill, appearance, adapts, glow, finger, shown, restSide)
    }

/** Reads how far a surface is lifted, from 0 to 1. */
internal fun interface GlassLiftSource {

    /**
     * Returns how far the surface is lifted.
     *
     * @return The lift, from 0 to 1.
     */
    fun lift(): Float
}

/** Reads the pill inside a surface. */
internal fun interface GlassPillSource {

    /**
     * Returns the pill inside a surface of [size].
     *
     * @param size The surface's size.
     * @return The pill in the surface's coordinates, or `null` for none.
     */
    fun pill(size: Size): GlassPill?
}

/**
 * Represents the modifier element of a surface of Liquid Glass.
 *
 * @property backdrop The backdrop to stand over.
 * @property style The material.
 * @property shape The glass's shape.
 * @property interactionSource The source of the presses that swell the glass, or `null` for none.
 * @property reduceMotion Whether motion is reduced.
 * @property lift Reads how far the surface is lifted beyond its own presses, or `null` for never.
 * @property pill Reads the pill inside the surface, or `null` for none.
 * @property appearance The appearance the glass reports to its content, or `null` for none.
 * @property adapts Whether thin glass turns light over a bright backdrop.
 * @property glow Reads how brightly the surface lights under the finger, or `null` to light it as far as it is lifted.
 * @property finger The light of a finger followed outside the surface, or `null` for a surface that follows its own.
 * @property shown Turns the material into what the surface shows of it at this frame, or `null` for the whole of it.
 * @property restSide Reads the shorter side, in pixels, the surface's edge and blur are made for, or `null` for its own.
 */
internal data class LiquidGlassElement(
    val backdrop: QuvenGlassBackdrop,
    val style: QuvenGlassStyle,
    val shape: Shape,
    val interactionSource: InteractionSource?,
    val reduceMotion: Boolean,
    val lift: GlassLiftSource?,
    val pill: GlassPillSource?,
    val appearance: QuvenGlassAppearance?,
    val adapts: Boolean,
    val glow: GlassLiftSource?,
    val finger: FingerLight?,
    val shown: ((QuvenGlassStyle) -> QuvenGlassStyle)?,
    val restSide: (() -> Float)?,
) : ModifierNodeElement<LiquidGlassNode>() {

    @RequiresApi(33)
    override fun create(): LiquidGlassNode = LiquidGlassNode(this)

    @RequiresApi(33)
    override fun update(node: LiquidGlassNode) {
        node.update(this)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenLiquidGlass"
        properties["style"] = style
        properties["shape"] = shape
    }
}

/**
 * Draws one Liquid Glass surface, or hands it to the [QuvenGlassContainer] it stands in.
 *
 * @param given What the surface is drawn with.
 */
@RequiresApi(33)
internal class LiquidGlassNode(private var given: LiquidGlassElement) : GlassPaintingNode(), CompositionLocalConsumerModifierNode {

    private val press = GlassPress()
    private val ownLight = FingerLight()
    private var finger: FingerNode? = null
    private val passingPresses = MutableInteractionSource()
    private var fingerWatch: Job? = null
    private var watchedBackdrop: QuvenGlassBackdrop? = null

    init {
        followFinger()
    }
    private val ownAppearance = QuvenGlassAppearance()
    private val tracker = GlassAppearanceTracker(::backdropReading, ::canTurn, ::isWindowShown)
    private var following = false
    private var probe: GlassBrightnessProbe? = null
    private var container: GlassContainerState? = null

    private val style: QuvenGlassStyle get() = given.style
    private val backdrop: QuvenGlassBackdrop get() = given.backdrop
    private val fingerLight: FingerLight get() = given.finger ?: ownLight

    /**
     * Draws the surface with what a recomposed modifier gives.
     *
     * @param given What the surface is drawn with.
     */
    fun update(given: LiquidGlassElement) {
        val before = this.given
        if (before.backdrop !== given.backdrop) unregister()
        this.given = given
        if (before.backdrop !== given.backdrop) register()
        follow()
        if (before.interactionSource != given.interactionSource || before.finger !== given.finger || before.style.touchPassesThrough != style.touchPassesThrough) followPresses()
        followFinger()
        invalidateGlass()
    }

    override fun onAttach() {
        register()
        followPresses()
        following = false
        follow()
        followFinger()
    }

    // Glass that holds no controls leaves the pointer to what lies beneath.
    private fun followFinger() {
        val holds = style.followsFinger && !style.touchPassesThrough && given.finger == null
        val held = finger
        if (holds && held == null) {
            finger = delegate(FingerNode(fingerLight))
        } else if (!holds && held != null) {
            undelegate(held)
            finger = null
            fingerLight.fade()
        }
        val watches = style.followsFinger && style.touchPassesThrough && isAttached
        if (fingerWatch != null && (!watches || watchedBackdrop !== backdrop)) {
            fingerWatch?.cancel()
            fingerWatch = null
            watchedBackdrop = null
            fingerLight.fade()
        }
        if (watches && fingerWatch == null) {
            watchedBackdrop = backdrop
            fingerWatch = coroutineScope.launch { watchBackdropFinger(backdrop) }
        }
    }

    // A finger the source sees within this surface presses it.
    private suspend fun watchBackdropFinger(watched: QuvenGlassBackdrop) {
        var press: PressInteraction.Press? = null
        snapshotFlow { watched.finger }.collect { at ->
            val own = coordinates?.takeIf { it.isAttached }
            val local = if (at != null && own != null) at - own.positionInRoot() else null
            val inside = local?.takeIf { own != null && Rect(Offset.Zero, own.size.toSize()).contains(it) }
            val held = press
            if (inside != null) {
                fingerLight.gather(inside)
                if (held == null) press = PressInteraction.Press(inside).also { passingPresses.emit(it) }
            } else if (held != null) {
                press = null
                passingPresses.emit(PressInteraction.Release(held))
            }
        }
    }

    override fun onDetach() {
        unregister()
        press.stop()
        fingerLight.stop(coroutineScope)
        fingerWatch?.cancel()
        fingerWatch = null
        watchedBackdrop = null
        tracker.stop()
        probe?.release()
        probe = null
        releasePainter()
    }

    override fun onMoved() {
        invalidateGlass()
    }

    /**
     * Returns this surface in the coordinates of [target], as its container draws it.
     *
     * @param target The container's coordinates.
     * @return The surface, or `null` while it is not placed or its shape is no rounded rectangle.
     */
    fun surfaceIn(target: LayoutCoordinates): GlassSurface? {
        val own = coordinates?.takeIf { it.isAttached } ?: return null
        return surface(own.size.toSize(), target.localPositionOf(own, Offset.Zero))
    }

    override fun ContentDrawScope.draw() {
        if (container == null) {
            val seen = given.shown?.invoke(style) ?: style
            surface(size, Offset.Zero)?.let { with(painter) { paint(listOf(it), backdrop, seen, blend = 0f) } }
        }
        drawContent()
    }

    private fun surface(size: Size, offset: Offset): GlassSurface? {
        // An empty surface would still join its neighbours.
        if (size.minDimension <= 0f) return null
        val form = GlassForm.of(given.shape, size, requireLayoutDirection(), requireDensity()) ?: return null
        // A press springing back passes below rest; its light does not.
        val springing = given.lift?.lift()?.takeIf { abs(it) > abs(press.value) } ?: press.value
        val lift = springing.coerceAtLeast(0f)
        val swell = springing * style.pressGrowth * min(size.width, size.height) / 2f
        val grown = pressScale(springing, with(requireDensity()) { style.pressExpansionOn(size.toDpSize()).toPx() }, max(size.width, size.height))
        val pill = given.pill?.pill(size)?.translate(offset)
        val answered = isAnsweredByAPanel()
        val glow = if (answered) 0f else given.glow?.lift() ?: lift
        val touch = if (style.followsFinger && !answered) fingerLight.over(offset, style, size, requireDensity()) else TouchLight.None
        val live = given.interactionSource != null || given.lift != null || given.glow != null || given.pill != null || style.followsFinger || form.wedge != 0f
        return GlassSurface(
            form.inflate(swell).scaled(grown).translate(offset),
            glow,
            pill,
            shownAppearance().lightness,
            style.pressWhite,
            touch,
            live,
            restSide = given.restSide?.invoke() ?: form.rect.minDimension,
        )
    }

    private fun shownAppearance(): QuvenGlassAppearance = given.appearance ?: ownAppearance

    // Glass reads the backdrop while it may turn light over it.
    private fun follow() {
        val wanted = given.adapts && style.adaptation != null
        if (wanted == following) return
        following = wanted
        if (wanted) tracker.start(coroutineScope, ::shownAppearance) { style.adaptation } else tracker.stop()
    }

    private fun isWindowShown(): Boolean = currentValueOf(LocalView).windowVisibility == View.VISIBLE

    // Only thin glass turns light.
    private fun canTurn(): Boolean {
        val own = coordinates?.takeIf { it.isAttached } ?: return false
        return given.adapts && style.adaptation != null && own.size.toSize().minDimension < with(requireDensity()) { style.thickSize.toPx() }
    }

    // Each probe has a cost; only adapting glass asks for one.
    private suspend fun backdropReading(): Float? {
        val own = coordinates?.takeIf { it.isAttached && !painter.isInsideSource } ?: return null
        val density = requireDensity()
        val source = backdrop.layer ?: return null
        val origin = backdrop.origin.takeUnless { it.isUnspecified } ?: return null
        val surface = Rect(own.positionInRoot() - origin, own.size.toSize())
        val area = surface.inflate(with(density) { AdaptationReach.toPx() }).intersect(Rect(Offset.Zero, source.size.toSize()))
        val probe = probe ?: GlassBrightnessProbe().also { probe = it }
        return probe.sample(source, area, density)
    }

    private fun register() {
        painter.attach(backdrop)
        if (painter.isInsideSource) return
        container = currentValueOf(LocalGlassContainer)?.takeIf { it.backdrop === backdrop && it.add(this) }
        if (container == null) backdrop.addReader(this)
    }

    private fun unregister() {
        if (!painter.isInsideSource) container?.remove(this) ?: backdrop.removeReader(this)
        container = null
    }

    private fun invalidateGlass() {
        container?.invalidate() ?: invalidateDraw()
    }

    private fun followPresses() {
        if (!isAttached) return
        val source = if (style.touchPassesThrough) passingPresses else given.interactionSource
        press.follow(coroutineScope, source, fingerLight.finger) { held -> PressSprings(style.slideSpring<Float>().after(TouchAnswerMillis)).spec(held, given.reduceMotion) }
        // The light of the finger belongs to this surface alone.
        if (given.finger == null) fingerLight.follow(coroutineScope, source)
    }
}

// How far around a surface its adaptation reads the backdrop.
private val AdaptationReach = 40.dp
