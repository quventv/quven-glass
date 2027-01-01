package tv.quven.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp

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
internal fun AlertPanel(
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
    // The whole alert grows under a finger.
    val held by animateFloatAsState(
        if (!reduceMotion && presses.any(AlertPress::isHeld)) 1f else 0f,
        ButtonSprings.rise,
        label = "alert press",
    )
    Column(
        request.modifier
            .width(width)
            .heightIn(max = maxHeight)
            .inkApart { shown() < 1f }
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
 * Represents the press of one action.
 *
 * @property interactions What its button is touched through.
 * @param held Whether a finger holds it.
 */
@Stable
internal class AlertPress(val interactions: MutableInteractionSource, held: State<Boolean>) {

    /** Gets a value indicating whether a finger holds the action. */
    val isHeld: Boolean by held
}

@Composable
internal fun rememberAlertPresses(count: Int): List<AlertPress> = List(count) {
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
internal fun ColumnScope.AlertContent(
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
            // Binds the last two words; the semantics keep the caller's text.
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

private val AlertShape = RoundedCornerShape(33.dp)
private val TextInset = 29.5.dp
private val TopInset = 22.5.dp
private val MessageGap = 7.3.dp
private val ActionInset = 15.5.dp
private val ActionGap = 8.dp
private val ActionHeight = 48.dp
private val BottomInset = 16.dp
private const val PressedScale = 1.016f
private const val LightUpMillis = 70
private const val LightDownMillis = 250
private const val ActionLight = 0.11f
private const val PressedActionLight = 0.047f
private val DestructiveInk = Color(0xFFFF4245)
private val MessageStyle = TextStyle(color = Color(0x99EBEBF5), fontSize = 15.sp, lineHeight = 18.sp)
private val ActionStyle = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
