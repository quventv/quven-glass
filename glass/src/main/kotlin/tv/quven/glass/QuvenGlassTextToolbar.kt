package tv.quven.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.CompletableDeferred

/**
 * Gives the text fields and selectable text in [content] the menu of cut, copy and paste on glass, as Apple's edit menu
 * draws it: a capsule of the actions the selection allows, parted by hairlines, standing above the selection or below it,
 * where the bars and the keyboard leave more room, and settling in as it appears.
 *
 * @param style The material of the menu's glass.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param textStyle The typeface of the actions' names; the menu sets their size and colour.
 * @param reduceMotion Whether motion is reduced: the menu then only fades.
 * @param content The content holding the text.
 */
@Composable
public fun ProvideQuvenGlassTextToolbar(
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    textStyle: TextStyle = TextStyle.Default,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val toolbar = remember { GlassTextToolbar() }
    val menus = remember { GlassTextContextMenuProvider() }
    val look = remember(style, backdrop, textStyle, reduceMotion) { EditMenuLook(style, backdrop, textStyle, reduceMotion) }
    ReadEditLabels(toolbar)
    var placed by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(Modifier.onPlaced { placed = it }) {
        CompositionLocalProvider(LocalTextToolbar provides toolbar, LocalTextContextMenuToolbarProvider provides menus) { content() }
        val box = placed?.takeIf { it.isAttached }
        val asked = menus.shown
        val legacy = toolbar.shown
        when {
            box != null && asked != null -> {
                val session = remember(asked) { object : TextContextMenuSession { override fun close() = menus.close() } }
                val actions = asked.data().components.filterIsInstance<TextContextMenuItem>().map { item ->
                    EditAction(item.label, editKindOf(item.key)) { item.onClick(session) }
                }
                if (actions.isNotEmpty()) {
                    EditMenu(asked, asked.contentBounds(box), box.positionInRoot(), actions, look, onDone = {})
                }
            }
            legacy != null -> {
                val origin = box?.positionInRoot() ?: Offset.Zero
                EditMenu(legacy, legacy.selection.translate(-origin), origin, legacy.actions, look, toolbar::hide)
            }
        }
    }
}

/**
 * The text context menu provider that draws the edit menu on glass: it holds the menu a text field asks for until the
 * field closes it or an action does.
 */
@Stable
internal class GlassTextContextMenuProvider : TextContextMenuProvider {

    /** Gets the menu shown, or `null` for none. */
    var shown: TextContextMenuDataProvider? by mutableStateOf(null)
        private set

    private var closing: CompletableDeferred<Unit>? = null

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
        val done = CompletableDeferred<Unit>()
        closing?.complete(Unit)
        closing = done
        shown = dataProvider
        try {
            done.await()
        } finally {
            if (shown === dataProvider) shown = null
        }
    }

    /** Closes the menu shown. */
    fun close() {
        closing?.complete(Unit)
    }
}

/** The text toolbar that asks for the edit menu on glass, which its provider draws. */
@Stable
internal class GlassTextToolbar : TextToolbar {

    /** Gets the menu shown, or `null` for none. */
    var shown: EditMenuRequest? by mutableStateOf(null)
        private set

    /** Gets or sets the names of the actions, read from the platform's own. */
    var labels: EditLabels = EditLabels.English

    override val status: TextToolbarStatus
        get() = if (shown != null) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        showMenu(rect, onCopyRequested, onPasteRequested, onCutRequested, onSelectAllRequested, null)
    }

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
        onAutofillRequested: (() -> Unit)?,
    ) {
        val actions = listOfNotNull(
            onCutRequested?.let { EditAction(labels.cut, EditKind.Cut, run = it) },
            onCopyRequested?.let { EditAction(labels.copy, EditKind.Copy, run = it) },
            onPasteRequested?.let { EditAction(labels.paste, EditKind.Paste, run = it) },
            onSelectAllRequested?.let { EditAction(labels.selectAll, EditKind.SelectAll, run = it) },
            onAutofillRequested?.let { EditAction(labels.autofill, EditKind.Autofill, run = it) },
        )
        shown = EditMenuRequest(rect, actions).takeIf { actions.isNotEmpty() }
    }

    override fun hide() {
        shown = null
    }
}
