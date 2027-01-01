package tv.quven.glass

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.reflect.KMutableProperty0

/**
 * The menu its entries stand in: its layout, colours and typeface, and what a finger does on it.
 *
 * @property metrics The layout of the rows.
 * @property colors The colours of the rows.
 * @property textStyle The typeface of the names and titles.
 * @property touch What a finger does on the menu.
 * @property contents How many entries carry a check or a glyph and how many sections a title.
 * @property onChosen Runs after any row is chosen.
 */
internal class OpenMenu(
    val metrics: QuvenGlassMenuMetrics,
    val colors: QuvenGlassMenuColors,
    val textStyle: TextStyle,
    val touch: MenuTouch,
    val contents: MenuContents,
    val onChosen: () -> Unit,
) {
    /** Gets the room the column of checks takes before every other row, nothing while the menu holds no choice. */
    val choiceShift: Dp
        get() = if (contents.choices > 0) metrics.choiceShift else 0.dp

    /** Gets how much wider the menu is for what it holds, a choice or an entry that opens a second menu. */
    val widening: Dp
        get() = maxOf(if (contents.choices > 0) metrics.choiceWidening else 0.dp, if (contents.submenus > 0) metrics.submenuWidening else 0.dp)

    /** Gets where a row's name stands: after the glyphs where any row has one, after the checks, or at the plain inset. */
    val labelStart: Dp
        get() = when {
            contents.glyphs > 0 -> metrics.labelStart + choiceShift
            contents.choices > 0 -> metrics.choiceLabelStart
            else -> metrics.plainLabelStart
        }

    /**
     * Adds the calling entry to [count] while it stays in the menu.
     *
     * @param count The tally the entry joins.
     */
    @Composable
    fun counts(count: KMutableProperty0<Int>) {
        DisposableEffect(this, count) {
            count.set(count.get() + 1)
            onDispose { count.set(count.get() - 1) }
        }
    }

    /**
     * Returns the colour a row's name and glyphs are drawn in.
     *
     * @param enabled Whether the row can be chosen.
     * @param ink The row's own colour.
     * @return The row's colour, or the disabled colour for a row that cannot be chosen.
     */
    fun inkOf(enabled: Boolean, ink: Color): Color = if (enabled) ink else colors.disabled
}

internal val LocalOpenMenu = staticCompositionLocalOf {
    OpenMenu(QuvenGlassMenuMetrics.Phone, QuvenGlassMenuColors.Standard, TextStyle.Default, MenuTouch(ScrollState(0)), MenuContents()) {}
}

/**
 * Lays out a submenu's entries under its head, in the order its menu lists its own.
 *
 * @param rising Whether the menus rise from their control.
 * @param content The entries.
 */
@Composable
internal fun EntriesColumn(rising: Boolean, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth(), verticalArrangement = entriesArrangement(rising, LocalOpenMenu.current.contents), content = content)

internal fun entriesArrangement(rising: Boolean, contents: MenuContents): Arrangement.Vertical =
    if (rising && contents.titles == 0) FromTheFoot else Arrangement.Top

// Places the entries from the foot up, the first at the foot.
private object FromTheFoot : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var top = sizes.sum()
        sizes.forEachIndexed { index, size ->
            top -= size
            outPositions[index] = top
        }
    }
}
