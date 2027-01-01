package tv.quven.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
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
 * Represents an action of a [QuvenGlassAlert].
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
 * Raises a confirmation of an action on glass: the alert without a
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
 * Raises a confirmation of an action beside the control that asked for it: a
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
    PointingPanel(state, expanded, onDismissRequest, modifier.width(width).semantics { paneTitle = title }, PointedOrigin.ConfirmationMotion) {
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
    // One spring drives the alert's opacity, its scale and the scrim.
    val presence = remember(request) { TimedValue(0f) }
    val finger = remember(request) { FingerTouch() }
    LaunchedEffect(request, request.standing) {
        if (request.standing) presence.animateTo(1f, ArrivalSpring) else presence.animateTo(0f, PresenceSpring, since = finger.leftAt)
        if (!request.standing) state.slot.release(request)
    }
    // Back never reaches what the alert covers.
    if (request.standing) BackHandler { request.onDismissRequest?.invoke() }
    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = ScreenDim * presence.value) }
            .touchedBy(finger)
            .pointerInput(request) { keepPresses() },
        contentAlignment = Alignment.Center,
    ) {
        // A press outside the panel closes a confirmation.
        if (request.dismissesOutside && request.standing) {
            Box(Modifier.matchParentSize().pointerInput(request) { detectTapGestures { request.onDismissRequest?.invoke() } })
        }
        // Centred between the bars and above the keyboard.
        BoxWithConstraints(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            AlertPanel(
                request = request,
                width = min(AlertWidth, maxWidth - AlertEdge * 2),
                maxHeight = maxHeight - AlertEdge * 2,
                style = remember(style) { style.forAlerts() },
                textStyle = textStyle,
                backdrop = backdrop,
                shown = { presence.value },
                // It scales down as it arrives and leaves at its own size.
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

private val AlertWidth = 319.dp
private val ConfirmationWidth = 240.dp
private val TabletConfirmationWidth = 288.5.dp
private val AlertEdge = 24.dp
private const val OpeningScale = 1.155f

// The curve of the title's size and brightness, and of the scrim.
private val PresenceSpring = spring<Float>(dampingRatio = 1f, stiffness = 511f, visibilityThreshold = 0.002f)
private val ArrivalSpring = PresenceSpring.after(24)

/**
 * Specifies the setting of a panel's title.
 *
 * @property style Its style.
 * @property alignment Where it stands in the panel, where it is narrower.
 * @property gap The room between the words and the actions.
 */
internal enum class AlertTitle(val style: TextStyle, val alignment: Alignment.Horizontal, val gap: Dp) {
    /** The title stands over a message and shares its start. */
    OverMessage(TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 20.3.sp, fontWeight = FontWeight.SemiBold), Alignment.Start, gap = 20.4.dp),

    /** The title stands alone, centred in the panel. */
    Alone(OverMessage.style.copy(fontWeight = FontWeight.Normal), Alignment.CenterHorizontally, gap = 17.9.dp),
}
