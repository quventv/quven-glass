package tv.quven.glass

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter

/**
 * Draws the head of an open submenu: its entry's glyph and name, in bold, and the chevron turning down as it opens; a
 * press on it closes the submenu.
 *
 * @param request The submenu.
 * @param onClose Invoked when the head is pressed.
 */
@Composable
internal fun SubmenuHead(request: SubmenuRequest, onClose: () -> Unit) {
    val menu = LocalOpenMenu.current
    MenuItemRow(
        label = request.label,
        onClick = onClose,
        modifier = Modifier,
        icon = request.icon,
        enabled = true,
        ink = menu.colors.label,
        kind = RowKind.SubmenuHead,
        trailing = { tint -> MenuChevron(tint, turn = { request.morph.progress.value }) },
    )
}

/** Draws the line under a submenu's head, which stands closer to the entries than one between two sections does. */
@Composable
internal fun SubmenuHeadDivider() = MenuDivider(LocalOpenMenu.current.metrics.dividerBelowHead)

/**
 * A submenu a [QuvenGlassSubmenu] opens over its menu, kept in step with the entry's parameters.
 *
 * @property morph The opening, which grows from the entry's row.
 */
internal class SubmenuRequest(val morph: QuvenGlassMorphState) {

    /** Gets or sets the entry's name, which heads the submenu. */
    var label: String by mutableStateOf("")

    /** Gets or sets the entry's glyph, or `null` for none. */
    var icon: Painter? by mutableStateOf(null)

    /** Gets or sets the submenu's entries. */
    var content: @Composable ColumnScope.() -> Unit by mutableStateOf({})
}

/**
 * The submenu a menu holds open, at most one at a time.
 *
 * @param form How it stands to the menu.
 */
@Stable
internal class SubmenuSlot(private val form: QuvenGlassSubmenuForm) {

    /** Gets the submenu standing open or closing, or `null` for none. */
    var shown: SubmenuRequest? by mutableStateOf(null)
        private set

    /** Gets or sets a value indicating whether the submenu shown is open rather than closing. */
    var expanded: Boolean by mutableStateOf(false)

    /**
     * Opens [request].
     *
     * @param request The submenu to open.
     */
    fun open(request: SubmenuRequest) {
        shown = request
        expanded = true
    }

    /** Closes the submenu standing open, which stays shown until its glass has returned to its row. */
    fun close() {
        expanded = false
    }

    /**
     * Forgets [request] once its glass has returned to its row.
     *
     * @param request The submenu to forget.
     */
    fun release(request: SubmenuRequest) {
        if (shown === request && !expanded) shown = null
    }

    /**
     * Returns what the menu gives up to its submenu, as far as that has come.
     *
     * @return The retreat, or none without a submenu.
     */
    fun retreat(): MenuRetreat = shown?.morph?.progress?.value?.coerceIn(0f, 1f)?.let(form.retreat::at) ?: MenuRetreat.None
}

/** Provides the submenu slot of the menu a [QuvenGlassMenuHost] draws, `null` inside a submenu. */
internal val LocalSubmenuSlot = staticCompositionLocalOf<SubmenuSlot?> { null }
