package tv.quven.glass

import android.os.Build
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource

/**
 * A menu of the actions a selection allows, as a text field asks for it.
 *
 * @property selection The selection's bounds, in the root's coordinates.
 * @property actions The actions, in the order they stand.
 */
internal class EditMenuRequest(val selection: Rect, val actions: List<EditAction>)

/**
 * Represents an action of an edit menu.
 *
 * @property label The action's name.
 * @property kind Which of the clipboard's and the selection's own actions this is, if any.
 * @property run Runs the action.
 */
internal class EditAction(val label: String, val kind: EditKind = EditKind.Other, val run: () -> Unit)

/**
 * The actions an edit menu knows by name.
 *
 * @property key The key the platform's text context menu gives the action, or `null` for the actions it does not name.
 * @property glyph The action's glyph, or `null` for none.
 * @property isClipboard Whether the action is one of the clipboard's, which head the expanded menu.
 */
internal enum class EditKind(val key: Any?, val glyph: ImageVector?, val isClipboard: Boolean = false) {
    Cut(TextContextMenuKeys.CutKey, EditGlyphs.Cut, isClipboard = true),
    Copy(TextContextMenuKeys.CopyKey, EditGlyphs.Copy, isClipboard = true),
    Paste(TextContextMenuKeys.PasteKey, EditGlyphs.Paste, isClipboard = true),
    SelectAll(TextContextMenuKeys.SelectAllKey, EditGlyphs.SelectAll),
    Autofill(TextContextMenuKeys.AutofillKey, EditGlyphs.Autofill),
    Other(key = null, glyph = null),
}

/**
 * Returns which known action a text context menu item's [key] names.
 *
 * @param key The item's key.
 * @return The action, or [EditKind.Other] for one the menu does not know.
 */
internal fun editKindOf(key: Any): EditKind = EditKind.entries.firstOrNull { it.key == key } ?: EditKind.Other

/**
 * The names of an edit menu's actions.
 *
 * @property cut The name of cutting.
 * @property copy The name of copying.
 * @property paste The name of pasting.
 * @property selectAll The name of selecting everything.
 * @property autofill The name of filling in automatically.
 */
internal class EditLabels(val cut: String, val copy: String, val paste: String, val selectAll: String, val autofill: String) {
    companion object {
        /** Gets the names used before the platform's are read. */
        val English: EditLabels = EditLabels("Cut", "Copy", "Paste", "Select All", "AutoFill")
    }
}

/**
 * Reads the platform's names of the edit actions into [toolbar].
 *
 * @param toolbar The toolbar whose names to set.
 */
@Composable
internal fun ReadEditLabels(toolbar: GlassTextToolbar) {
    toolbar.labels = EditLabels(
        stringResource(android.R.string.cut),
        stringResource(android.R.string.copy),
        stringResource(android.R.string.paste),
        stringResource(android.R.string.selectAll),
        // Autofill has a platform label from Android 8.1 on.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) stringResource(android.R.string.autofill) else EditLabels.English.autofill,
    )
}
