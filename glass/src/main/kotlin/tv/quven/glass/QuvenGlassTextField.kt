package tv.quven.glass

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Draws Apple's rounded-border text field: a hairline frame holding one line, its placeholder while it is empty.
 *
 * @param value The text.
 * @param onValueChange Invoked with the text as it is typed.
 * @param placeholder The words shown while the field is empty.
 * @param modifier Modifier applied to the field, which fills the width it is given.
 * @param enabled Whether the field takes input.
 * @param textStyle The style of the text, merged over the system's.
 * @param keyboardOptions The software keyboard's options.
 * @param keyboardActions What the keyboard's action key does.
 * @param visualTransformation How the text is drawn, as a password's dots.
 * @param borderColor The colour of the frame.
 * @param cursorColor The colour of the caret.
 * @param label The field's name, for accessibility; the placeholder where `null`.
 * @param trailing Draws at the field's end, such as a press that reveals a password.
 */
@Composable
public fun QuvenGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = TextStyle.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    borderColor: Color = FieldBorder,
    cursorColor: Color = SliderActiveColor,
    label: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val written = FieldText.merge(textStyle)
    val words = if (enabled) written else written.copy(color = written.color.copy(alpha = written.color.alpha * DisabledShare))
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label ?: placeholder },
        enabled = enabled,
        textStyle = words,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(cursorColor),
        decorationBox = { field ->
            Row(
                Modifier
                    .heightIn(min = FieldHeight)
                    .border(FieldBorderWidth, borderColor, FieldShape)
                    .padding(start = FieldInset, end = FieldInset, bottom = TextRise * 2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        BasicText(placeholder, style = words.copy(color = PlaceholderColor), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    field()
                }
                trailing?.invoke()
            }
        },
    )
}

private const val DisabledShare = 0.3f
private val FieldHeight = 34.dp
private val FieldInset = 7.dp
private val TextRise = 0.33.dp
private val FieldBorderWidth = Dp.Hairline
private val FieldShape = RoundedCornerShape(6.dp)
private val FieldBorder = Color.White.copy(alpha = 0.2f)
private val PlaceholderColor = SystemFills.Quiet
private val FieldText = TextStyle(color = Color.White, fontSize = 17.sp)
