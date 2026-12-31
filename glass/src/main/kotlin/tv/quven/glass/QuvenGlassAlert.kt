package tv.quven.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp

/** The part an action of a [QuvenGlassAlert] plays, which sets how its name is drawn. */
public enum class QuvenGlassAlertRole {
    /** An ordinary action. */
    Default,

    /** The action that leaves things as they were. */
    Cancel,

    /** An action that cannot be undone, named in red. */
    Destructive,
}

/**
 * One action of a [QuvenGlassAlert]: a capsule holding its name.
 *
 * @property label The action's name.
 * @property onClick Invoked when the action is chosen; the alert closes once its owner stops drawing it.
 * @property role The part the action plays.
 * @property enabled Whether the action can be chosen.
 * @property modifier Modifier applied to the action's capsule.
 */
@Immutable
public class QuvenGlassAlertAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val role: QuvenGlassAlertRole = QuvenGlassAlertRole.Default,
    public val enabled: Boolean = true,
    public val modifier: Modifier = Modifier,
)

/**
 * The alerts a screen raises: one stands at a time, in the [QuvenGlassAlertHost] it is given to, while every
 * [QuvenGlassAlert] under [LocalQuvenGlassAlertHost] raises its own.
 */
@Stable
public class QuvenGlassAlertHostState internal constructor() {

    /** Gets the alert standing or fading away. */
    internal val slot: PresentationSlot<AlertRequest> = PresentationSlot()
}

/**
 * Creates and remembers a [QuvenGlassAlertHostState].
 *
 * @return The state.
 */
@Composable
public fun rememberQuvenGlassAlertHostState(): QuvenGlassAlertHostState = remember { QuvenGlassAlertHostState() }

/** Gets the alerts the screen's [QuvenGlassAlert]s raise, or `null` where no host is provided. */
public val LocalQuvenGlassAlertHost: ProvidableCompositionLocal<QuvenGlassAlertHostState?> = staticCompositionLocalOf { null }

/**
 * Raises an alert on glass in the middle of the screen, as Apple's alerts stand: the screen dims behind it while it
 * settles from a little larger, and it fades away when it is no longer drawn. The title and the message stand at its
 * start, over its actions: two side by side, more one above another, in the order given. The alert stands while this
 * is drawn; Back invokes [onDismissRequest], and a press outside it does nothing.
 *
 * @param title The alert's question or statement.
 * @param actions The alert's actions, in the order they are drawn.
 * @param modifier Modifier applied to the alert's glass.
 * @param message What the alert explains under its title, or `null` for nothing.
 * @param onDismissRequest Invoked on Back, or `null` for an alert Back does not close.
 * @param content Draws more under the message, such as a box to tick, or `null` for nothing.
 * @throws IllegalStateException No [QuvenGlassAlertHost] is provided above the alert.
 */
@Composable
public fun QuvenGlassAlert(
    title: String,
    actions: List<QuvenGlassAlertAction>,
    modifier: Modifier = Modifier,
    message: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    RaiseAlert(title, actions, modifier, message, onDismissRequest, dismissesOutside = false, content)
}

/**
 * Raises a confirmation of an action on glass, as Apple's confirmation dialog stands on an iPhone: the alert without a
 * cancel action, which a press outside it or Back closes, its actions one above another.
 *
 * @param title The question.
 * @param actions The actions that confirm, in the order they are drawn.
 * @param onDismissRequest Invoked on Back and on a press outside the dialog.
 * @param modifier Modifier applied to the dialog's glass.
 * @param message What the dialog explains under its title, or `null` for nothing.
 * @throws IllegalStateException No [QuvenGlassAlertHost] is provided above the dialog.
 */
@Composable
public fun QuvenGlassConfirmationDialog(
    title: String,
    actions: List<QuvenGlassAlertAction>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    RaiseAlert(title, actions, modifier, message, onDismissRequest, dismissesOutside = true, content = null)
}

/**
 * Raises a confirmation of an action beside the control that asked for it, as Apple's confirmation dialog stands since iOS 27: a
 * popover pointing at the control over a screen that is not dimmed, which a press outside it or Back closes.
 *
 * @param state The opening, whose control [quvenGlassAnchor] marks.
 * @param expanded Whether the confirmation stands open.
 * @param title The question.
 * @param actions The actions that confirm, one above another in the order given.
 * @param onDismissRequest Invoked on Back and on a press outside the confirmation.
 * @param modifier Modifier applied to the confirmation.
 * @param message What the confirmation explains under its title, or `null` for nothing.
 * @param textStyle The style its words start from.
 * @throws IllegalStateException No [QuvenGlassMenuHost] is provided above the confirmation.
 */
@Composable
public fun QuvenGlassConfirmationDialog(
    state: QuvenGlassMorphState,
    expanded: Boolean,
    title: String,
    actions: List<QuvenGlassAlertAction>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    textStyle: TextStyle = TextStyle.Default,
) {
    val width = if (standsInTabletWindow()) TabletConfirmationWidth else ConfirmationWidth
    QuvenGlassPopover(state, expanded, onDismissRequest, modifier.width(width).semantics { paneTitle = title }) {
        AlertContent(title, message, actions, rememberAlertPresses(actions.size), textStyle, sideBySide = false, words = if (message == null) AlertTitle.Alone else AlertTitle.OverMessage)
    }
}

@Composable
private fun RaiseAlert(
    title: String,
    actions: List<QuvenGlassAlertAction>,
    modifier: Modifier,
    message: String?,
    onDismissRequest: (() -> Unit)?,
    dismissesOutside: Boolean,
    content: (@Composable ColumnScope.() -> Unit)?,
) {
    val host = checkNotNull(LocalQuvenGlassAlertHost.current) { "A QuvenGlassAlert needs a QuvenGlassAlertHost above it." }
    val request = remember { AlertRequest() }
    SideEffect { request.update(title, message, actions, modifier, onDismissRequest, dismissesOutside, content) }
    PresentWhileComposed(host.slot, request)
}

/**
 * Draws the alert a screen has raised above everything drawn before it, over a veil that dims the screen and keeps its
 * presses from what lies under it. Place it last in the screen's root, where it fills the window, and provide [state]
 * through [LocalQuvenGlassAlertHost] to the content.
 *
 * @param state The alerts the screen raises.
 * @param modifier Modifier applied to the host, which fills its parent.
 * @param style The material of the alert's glass.
 * @param textStyle The typeface of the alert's title, message and actions.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced: the alert then fades in at its own size.
 */
@Composable
public fun QuvenGlassAlertHost(
    state: QuvenGlassAlertHostState,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    textStyle: TextStyle = TextStyle.Default,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
) {
    val request = state.slot.shown ?: return
    // One spring brings the alert in and takes it away: how much of it shows, how dark the screen is and how large it opens.
    val presence = remember(request) { Animatable(0f) }
    LaunchedEffect(request, request.standing) {
        presence.animateTo(if (request.standing) 1f else 0f, PresenceSpring)
        if (!request.standing) state.slot.release(request)
    }
    // Taken even with nothing to invoke, so Back never reaches what the alert covers.
    if (request.standing) BackHandler { request.onDismissRequest?.invoke() }
    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = ScreenDim * presence.value) }
            .pointerInput(request) { keepPresses() },
        contentAlignment = Alignment.Center,
    ) {
        // Behind the panel, so a press on the screen around a confirmation closes it while one on the panel does not.
        if (request.dismissesOutside && request.standing) {
            Box(Modifier.matchParentSize().pointerInput(request) { detectTapGestures { request.onDismissRequest?.invoke() } })
        }
        // Centred between the bars, and above the keyboard, as the system centres its own.
        BoxWithConstraints(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            AlertPanel(
                request = request,
                width = min(AlertWidth, maxWidth - AlertEdge * 2),
                maxHeight = maxHeight - AlertEdge * 2,
                style = remember(style) { style.forAlerts() },
                textStyle = textStyle,
                backdrop = backdrop,
                shown = { presence.value },
                // It settles from larger as it comes, and goes at its own size.
                settle = { if (reduceMotion || !request.standing) 1f else lerp(OpeningScale, 1f, presence.value) },
                reduceMotion = reduceMotion,
            )
        }
    }
}

/**
 * An alert raised in a [QuvenGlassAlertHost]: what [QuvenGlassAlert] last drew, kept while the alert fades away.
 */
@Stable
internal class AlertRequest : GlassPresentation() {

    /** Gets the alert's title. */
    var title: String by mutableStateOf("")
        private set

    /** Gets the alert's message, or `null` for none. */
    var message: String? by mutableStateOf(null)
        private set

    /** Gets the alert's actions. */
    var actions: List<QuvenGlassAlertAction> by mutableStateOf(emptyList())
        private set

    /** Gets the modifier applied to the alert's glass. */
    var modifier: Modifier by mutableStateOf(Modifier)
        private set

    /** Gets what Back invokes, or `null` where Back does not close the alert. */
    var onDismissRequest: (() -> Unit)? by mutableStateOf(null)
        private set

    /** Gets whether a press outside the alert dismisses it, as a confirmation does. */
    var dismissesOutside: Boolean by mutableStateOf(false)
        private set

    /** Gets what the alert draws under its message, or `null` for nothing. */
    var content: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
        private set

    /**
     * Takes what the alert's owner draws now.
     *
     * @param title The alert's title.
     * @param message The alert's message, or `null` for none.
     * @param actions The alert's actions.
     * @param modifier The modifier applied to the alert's glass.
     * @param onDismissRequest What Back invokes, or `null` for nothing.
     * @param dismissesOutside Whether a press outside the alert invokes [onDismissRequest] too.
     * @param content What the alert draws under its message, or `null` for nothing.
     */
    fun update(
        title: String,
        message: String?,
        actions: List<QuvenGlassAlertAction>,
        modifier: Modifier,
        onDismissRequest: (() -> Unit)?,
        dismissesOutside: Boolean,
        content: (@Composable ColumnScope.() -> Unit)?,
    ) {
        this.title = title
        this.message = message
        this.actions = actions
        this.modifier = modifier
        this.onDismissRequest = onDismissRequest
        this.dismissesOutside = dismissesOutside
        this.content = content
    }
}

/**
 * Draws an alert's glass: its title and message at its start over its actions, grown by [settle] and by a press on an
 * action, and as opaque as [shown]. Words too long for the window scroll above actions that stay in view.
 *
 * @param request The alert.
 * @param width The alert's width.
 * @param maxHeight The most the alert may stand tall.
 * @param style The material of the glass.
 * @param textStyle The typeface of the alert's words.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param shown Reads the alert's opacity, from 0 to 1.
 * @param settle Reads how large the alert draws, as a share of its own size.
 * @param reduceMotion Whether motion is reduced: a press then does not grow the alert.
 */
@Composable
private fun AlertPanel(
    request: AlertRequest,
    width: Dp,
    maxHeight: Dp,
    style: QuvenGlassStyle,
    textStyle: TextStyle,
    backdrop: QuvenGlassBackdrop?,
    shown: () -> Float,
    settle: () -> Float,
    reduceMotion: Boolean,
) {
    val presses = rememberAlertPresses(request.actions.size)
    // Under the finger the whole alert grows a little, as the system's does.
    val held by animateFloatAsState(
        if (!reduceMotion && presses.any(AlertPress::isHeld)) 1f else 0f,
        ButtonSprings.rise,
        label = "alert press",
    )
    Column(
        request.modifier
            .width(width)
            .heightIn(max = maxHeight)
            .graphicsLayer {
                val grown = settle() * lerp(1f, PressedScale, held)
                scaleX = grown
                scaleY = grown
                alpha = shown()
            }
            .liquidGlass(
                backdrop = backdrop,
                style = style,
                shape = AlertShape,
                reduceMotion = reduceMotion,
                adapts = false,
            )
            .pointerInput(request) { keepPresses() }
            .semantics {
                paneTitle = request.title
                request.onDismissRequest?.let { close ->
                    dismiss {
                        close()
                        true
                    }
                }
            }
            .focusGroup(),
    ) {
        AlertContent(request.title, request.message, request.actions, presses, textStyle, sideBySide = request.actions.size == 2, content = request.content)
    }
}

/** Returns these words with an unbreakable space before the last of them. */
private fun String.withLastWordsJoined(): String {
    val space = lastIndexOf(' ')
    return if (space < 0) this else replaceRange(space, space + 1, "\u00A0")
}

/**
 * One action's press.
 *
 * @property interactions What its button is touched through.
 * @param held Whether a finger holds it.
 */
@Stable
private class AlertPress(val interactions: MutableInteractionSource, held: State<Boolean>) {

    /** Gets a value indicating whether a finger holds the action. */
    val isHeld: Boolean by held
}

@Composable
private fun rememberAlertPresses(count: Int): List<AlertPress> = List(count) {
    val interactions = remember { MutableInteractionSource() }
    val held = interactions.collectIsPressedAsState()
    remember(interactions, held) { AlertPress(interactions, held) }
}

/**
 * Draws what an alert or a confirmation says and the actions it offers, whatever glass it stands on.
 *
 * @param title Its title.
 * @param message What it explains under the title, or `null` for nothing.
 * @param actions Its actions, in the order they are drawn.
 * @param presses The press of each action.
 * @param textStyle The style its words start from.
 * @param sideBySide Whether the actions share a row; otherwise, they stand one above another.
 * @param words How the title is set.
 * @param content Draws what the caller adds under the message, or `null` for nothing.
 */
@Composable
private fun ColumnScope.AlertContent(
    title: String,
    message: String?,
    actions: List<QuvenGlassAlertAction>,
    presses: List<AlertPress>,
    textStyle: TextStyle,
    sideBySide: Boolean,
    words: AlertTitle = AlertTitle.OverMessage,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .fillMaxWidth()
            .padding(start = TextInset, end = TextInset, top = TopInset),
    ) {
        GlassWords(title, Modifier.align(words.alignment), style = textStyle.merge(words.style))
        message?.let {
            Spacer(Modifier.height(MessageGap))
            // The last word never stands alone on its line; what is read out and looked for stays as the caller wrote it.
            GlassWords(it.withLastWordsJoined(), Modifier.clearAndSetSemantics { text = AnnotatedString(it) }, style = textStyle.merge(MessageStyle))
        }
        content?.invoke(this)
    }
    Spacer(Modifier.height(words.gap))
    val arrangement = Arrangement.spacedBy(ActionGap)
    val inset = Modifier.padding(horizontal = ActionInset).fillMaxWidth()
    if (sideBySide) {
        Row(inset, horizontalArrangement = arrangement) {
            actions.zip(presses) { action, press -> AlertButton(action, press, textStyle, Modifier.weight(1f)) }
        }
    } else {
        Column(inset, verticalArrangement = arrangement) {
            actions.zip(presses) { action, press -> AlertButton(action, press, textStyle, Modifier.fillMaxWidth()) }
        }
    }
    Spacer(Modifier.height(BottomInset))
}

/**
 * Draws one action of an alert: a capsule that adds a little white to what it covers, less of it while it is pressed, holding the action's name.
 *
 * @param action The action.
 * @param press Its press.
 * @param textStyle The typeface of the action's name.
 * @param modifier Modifier applied to the capsule, which sizes it across.
 */
@Composable
private fun AlertButton(
    action: QuvenGlassAlertAction,
    press: AlertPress,
    textStyle: TextStyle,
    modifier: Modifier,
) {
    val lit by animateFloatAsState(if (press.isHeld) 1f else 0f, tween(if (press.isHeld) LightUpMillis else LightDownMillis), label = "alert action")
    val destructive = action.role == QuvenGlassAlertRole.Destructive
    val ink = if (destructive) DestructiveInk else Color.White
    Box(
        modifier
            .then(action.modifier)
            .height(ActionHeight)
            .clip(CircleShape)
            .drawBehind {
                drawRect(Color.White, alpha = lerp(ActionLight, PressedActionLight, lit), blendMode = BlendMode.Plus)
            }
            .clickable(press.interactions, indication = null, enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .dimmedUnless(action.enabled),
        contentAlignment = Alignment.Center,
    ) {
        GlassWords(action.label, if (destructive) Modifier.quvenGlassInk() else Modifier, style = textStyle.merge(ActionStyle.copy(color = ink)), maxLines = 1)
    }
}


// Measured on the system's alert on an iPad.
private val AlertWidth = 319.dp
private val ConfirmationWidth = 240.dp

// Read on an iPad with iPadOS 27, whatever a confirmation says.
private val TabletConfirmationWidth = 288.5.dp
private val AlertEdge = 24.dp
private val AlertShape = RoundedCornerShape(33.dp)
private val TextInset = 29.5.dp
private val TopInset = 22.5.dp
private val MessageGap = 7.3.dp
private val ActionInset = 15.5.dp
private val ActionGap = 8.dp
private val ActionHeight = 48.dp
private val BottomInset = 16.dp
private const val OpeningScale = 1.155f
private const val PressedScale = 1.016f
// Read on an iPhone with iOS 27: the title's size and brightness and the screen behind follow this one curve, within 3%.
private val PresenceSpring = spring<Float>(dampingRatio = 1f, stiffness = 511f, visibilityThreshold = 0.002f)
private const val LightUpMillis = 70
private const val LightDownMillis = 250
private const val ActionLight = 0.11f
private const val PressedActionLight = 0.047f
private val DestructiveInk = Color(0xFFFF4245)
/**
 * How the title of a panel is set.
 *
 * @property style Its style.
 * @property alignment Where it stands in the panel, where it is narrower.
 * @property gap The room between the words and the actions.
 */
private enum class AlertTitle(val style: TextStyle, val alignment: Alignment.Horizontal, val gap: Dp) {
    /** Over a message, whose start it shares. */
    OverMessage(TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 20.3.sp, fontWeight = FontWeight.SemiBold), Alignment.Start, gap = 20.4.dp),

    /** Alone, as plain words in the middle, as read on an iPhone and an iPad under a confirmation that says no more. */
    Alone(OverMessage.style.copy(fontWeight = FontWeight.Normal), Alignment.CenterHorizontally, gap = 17.9.dp),
}

private val MessageStyle = TextStyle(color = Color(0x99EBEBF5), fontSize = 15.sp, lineHeight = 18.sp)
private val ActionStyle = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
