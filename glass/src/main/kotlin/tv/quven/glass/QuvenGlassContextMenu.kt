package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp

/**
 * Lifts [content], a card, out of the screen on a long press and opens its glass menu beside it, as a system context menu does: the card
 * grows and casts a soft shadow while it is held, the screen dims behind it as it lifts, and the menu grows out of the card's glass, below
 * it where it fits and above it otherwise, or beside it on a phone on its side. A press runs [onClick]; the menu closes on a choice, a
 * press elsewhere or Back, and the card settles back into its place.
 *
 * @param menu The menu's entries: [QuvenGlassMenuTitle], [QuvenGlassMenuItem], [QuvenGlassMenuChoice] and
 * [QuvenGlassMenuDivider].
 * @param onClick Invoked when the card is pressed.
 * @param modifier Modifier applied to the card.
 * @param enabled Whether the card answers presses and long presses.
 * @param onClickLabel The name accessibility services give the press, or `null` for theirs.
 * @param menuLabel The name accessibility services give the long press that opens the menu, or `null` for theirs.
 * @param reduceMotion Whether motion is reduced: the card then does not grow while it is held.
 * @param interactionSource The source of the card's presses and focus, or `null` for one of its own.
 * @param preview Draws what lifts out of the screen in the card's place, at its own size, or `null` to lift the card
 * itself, larger by [QuvenGlassMenuMetrics.previewLift].
 * @param content Draws the card.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun QuvenGlassContextMenuBox(
    menu: @Composable ColumnScope.() -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    menuLabel: String? = null,
    reduceMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    preview: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberQuvenGlassMorphState()
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val card = rememberGraphicsLayer()
    val own = rememberGraphicsLayer()
    var ownSize by remember { mutableStateOf(IntSize.Zero) }
    val held = remember { HeldCard() }
    val system = LocalViewConfiguration.current
    val configuration = remember(system) { ContextMenuViewConfiguration(system) }
    val pressed by interactions.collectIsPressedAsState()
    LaunchedEffect(pressed, held.isOpen, reduceMotion) { held.answer(pressed && !reduceMotion, configuration.longPressTimeoutMillis.toInt()) }
    // The content of the card keeps the platform's long-press time.
    CompositionLocalProvider(LocalViewConfiguration provides configuration) {
        Box(
            modifier
                .quvenGlassAnchor(state)
                .graphicsLayer {
                    alpha = if (state.isShown) 0f else 1f
                    scaleX = held.growth
                    scaleY = held.growth
                }
                .dropShadow(HeldCardShape) {
                    radius = HeldCardShadow.radius.toPx()
                    alpha = HeldCardShadow.alpha * held.shadow
                }
                .drawWithContent {
                    card.record { this@drawWithContent.drawContent() }
                    drawLayer(card)
                }
                .combinedClickable(
                    interactionSource = interactions,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onLongClickLabel = menuLabel,
                    onLongClick = held::open,
                    onClick = onClick,
                ),
        ) {
            CompositionLocalProvider(LocalViewConfiguration provides system) {
                content()
                if (preview != null) PreviewRecording(own, { ownSize = it }, preview)
            }
        }
    }
    val lifted = remember(preview != null) {
        if (preview != null) GlassMenuPreview(own, held::liftedFrom) { ownSize } else GlassMenuPreview(card, held::liftedFrom)
    }
    val opening = remember(state) { ContextMenuOpening(state, lifted) }
    SideEffect { opening.preview = lifted }
    PresentOpening(opening, held.isOpen, held::close, Modifier, Modifier, content = menu)
}

/** A card under a finger, which grows while it is held, and the size it lifts from once its menu opens. */
@Stable
private class HeldCard {

    private val grown = Animatable(1f)

    /** Gets a value indicating whether the card's menu is open. */
    var isOpen: Boolean by mutableStateOf(false)
        private set

    /** Gets how large the card's preview stands as it starts to lift, as a share of the card's own size. */
    var liftedFrom: Float by mutableFloatStateOf(1f)
        private set

    /** Gets how large the card stands, as a share of its own size. */
    val growth: Float
        get() = grown.value

    /** Gets how much of its shadow the card casts, which comes in the middle of its growth. */
    val shadow: Float
        get() = smoothstep(ShadowComes, ShadowStands, (grown.value - 1f) / (HeldGrowth - 1f))

    /** Opens the menu, its preview lifting from the size the card was held at. */
    fun open() {
        liftedFrom = grown.value
        isOpen = true
    }

    /** Closes the menu, its preview settling back to the card's own size. */
    fun close() {
        liftedFrom = 1f
        isOpen = false
    }

    /**
     * Animates the card's growth while a finger holds it, and its return once released. Hidden while its preview stands lifted,
     * the card waits at its own size for its menu to close.
     *
     * @param held Whether a finger holds it.
     * @param millis How long it is held before its menu opens.
     */
    suspend fun answer(held: Boolean, millis: Int) {
        when {
            isOpen -> grown.snapTo(1f)
            held -> grown.animateTo(HeldGrowth, tween(millis - GrowthDelayMillis, GrowthDelayMillis, GrowthEasing))
            else -> grown.animateTo(1f, spring())
        }
    }
}

/**
 * A menu beside the control it lifts out of the dimmed screen.
 *
 * @param preview What lifts.
 */
internal class ContextMenuOpening(morph: QuvenGlassMorphState, preview: GlassMenuPreview) : GlassOpening(morph) {

    // A finger on a card usually scrolls or opens it.
    override val isReadiedByTouch: Boolean get() = false

    /** Gets or sets what lifts out of the screen. */
    var preview: GlassMenuPreview by mutableStateOf(preview)

    @Composable
    override fun Draw(stage: OpeningStage) {
        val look = stage.look
        val control = stage.controlOf(morph)
        val density = LocalDensity.current
        val card = LiftedCard.of(preview, control, stage, look.metrics.previewLift, density)
        val shift = card.shift + Offset(0f, morph.openBounds?.let { card.layout.follow(card.bounds, it, stage.room, density) } ?: 0f)
        // The menu's glass stands over the page, its veil and the card.
        val together = remember { QuvenGlassBackdrop() }
        val ground = look.backdrop?.let { together }
        val veil = if (expanded) LiftedVeil.Rising else LiftedVeil.Returning
        LiftedPreview(preview, control, shift, look.metrics.previewLift, card.fit, Modifier.quvenGlassSource(together, beneath = listOfNotNull(look.backdrop)), veil) { morph.progress.value }
        // The menu scrolls where the card leaves it too little room.
        OpenedMenu(this, stage, stage.panelHeight(taken = card.layout.takenBy(card.bounds.height, density)), ground) { entries ->
            ArrivingPanel(
                state = morph,
                expanded = expanded,
                origin = LiftedCardOrigin(control.center, density),
                anchor = control,
                placement = card.layout.placement.within(stage.room.top, stage.room.bottom).around(card.bounds),
                modifier = Modifier.fillMaxSize(),
                glass = look.menuGlass.over(ground),
                content = entries,
            )
        }
    }
}

/**
 * The origin of a menu that leaves the card it belongs to: a drop of glass at the card's middle.
 *
 * @param centre The card's middle, before it lifts.
 * @param density The density the drop is measured in.
 */
internal class LiftedCardOrigin(centre: Offset, density: Density) : GlassOrigin {
    private val drop = Rect(centre, with(density) { DropDiameter.toPx() } / 2f)

    override val motion: ArrivalMotion get() = LiftMotion

    override fun seed(open: Rect): Rect = drop

    private companion object {
        val DropDiameter = 60.dp

        val LiftMotion = ArrivalMotion(spring(dampingRatio = 0.88f, stiffness = 732f), closing = spring<Float>(dampingRatio = 1f, stiffness = 525f).after(16))
    }
}

/**
 * The control a context menu lifts out of the screen: the layer it records itself into and the size it lifts from.
 *
 * @property layer The layer the control, or the preview drawn in its place, records itself into.
 * @property liftedFrom Reads the size the control grows from as it lifts, a share of its own; 1 once the menu closes.
 * @property ownSize Reads the size of the preview drawn in the control's place, or `null` when the control lifts itself.
 */
internal class GlassMenuPreview(
    val layer: GraphicsLayer,
    val liftedFrom: () -> Float,
    val ownSize: (() -> IntSize)? = null,
) {

    /**
     * Returns the size of what lifts, unscaled: the preview's own, or the control's.
     *
     * @param anchor The control's bounds.
     * @return The size, in pixels.
     */
    fun imageSize(anchor: Rect): Size = ownSize?.invoke()?.takeIf { it != IntSize.Zero }?.toSize() ?: anchor.size

    /**
     * Returns the share of its size what lifts stands at once the menu is open: a preview at its own size, the control
     * at [controlLift].
     *
     * @param controlLift The share a control lifting itself grows to.
     * @return The share.
     */
    fun lift(controlLift: Float): Float = if (ownSize == null) controlLift else 1f

    /**
     * Returns the bounds of what lifts once the menu is open, centred on the control.
     *
     * @param anchor The control's bounds.
     * @param controlLift The share a control lifting itself grows to.
     * @return The bounds, before any shift.
     */
    fun lifted(anchor: Rect, controlLift: Float): Rect {
        val size = imageSize(anchor) * lift(controlLift)
        return Rect(anchor.center - Offset(size.width / 2f, size.height / 2f), size)
    }

    /**
     * Returns how large what lifts draws, as a share of its own size, [progress] of the way to its menu standing open:
     * from the size the control was held at to [lift].
     *
     * @param progress How far the menu has opened, from 0 to 1, past 1 while its spring overshoots.
     * @param lift The share it lifts to once its menu stands open.
     * @param anchor The control's bounds.
     * @return The share.
     */
    fun scaleAt(progress: Float, lift: Float, anchor: Rect): Float {
        val image = imageSize(anchor)
        val from = if (image.width > 0f) liftedFrom() * anchor.width / image.width else liftedFrom()
        return lerp(from, lift, progress)
    }
}

/**
 * Composes [preview] without drawing it, measured at its own size, and records it into [layer] for a context menu to
 * lift.
 *
 * @param layer The layer the preview records into.
 * @param onSize Invoked with the preview's size each time it is measured.
 * @param preview Draws the preview.
 */
@Composable
private fun PreviewRecording(layer: GraphicsLayer, onSize: (IntSize) -> Unit, preview: @Composable () -> Unit) {
    var measured by remember { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                measured = IntSize(placeable.width, placeable.height)
                onSize(measured)
                layout(0, 0) { placeable.place(0, 0) }
            }
            .drawWithContent {
                layer.record(size = measured) { this@drawWithContent.drawContent() }
            }
            // A picture of the card, which accessibility services already read.
            .clearAndSetSemantics {},
    ) { Box(Modifier.clip(PreviewShape)) { preview() } }
}

/** The room between a lifted card and its menu. */

/**
 * The view configuration of a context menu's card: the platform's, its long press at least [ContextMenuHoldMillis] long.
 *
 * @param system The system's view configuration.
 */
private class ContextMenuViewConfiguration(private val system: ViewConfiguration) : ViewConfiguration by system {
    override val longPressTimeoutMillis: Long
        get() = maxOf(system.longPressTimeoutMillis, ContextMenuHoldMillis)
}

/** The shape a preview of a card's own lifts in, whatever the preview's own corners. */
private val PreviewShape = RoundedCornerShape(22.dp)

/** The time a card is held before its context menu opens, which shows two frames later. */
private const val ContextMenuHoldMillis = 765L

/** The scale a held card reaches as its context menu opens. */
private const val HeldGrowth = 1.08f

/** The shares of a held card's growth between which its shadow comes. */
private const val ShadowComes = 0.22f
private const val ShadowStands = 0.75f

/** The time a card is held before it starts to grow. */
private const val GrowthDelayMillis = 170

/** The easing of a held card's growth. */
private val GrowthEasing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)

