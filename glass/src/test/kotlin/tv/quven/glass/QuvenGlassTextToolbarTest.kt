package tv.quven.glass

import androidx.compose.foundation.text.contextmenu.data.TextContextMenuData
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuvenGlassTextToolbarTest {

    @Test
    fun actionsThatFit_allStand_withNoChevron() {
        assertEquals(3, editMenuFit(listOf(60, 60, 60), room = 182, more = 40, hairline = 1))
    }

    @Test
    fun actionsTooWide_leaveRoomForTheChevron_andTheFirstAlwaysStands() {
        assertEquals(2, editMenuFit(listOf(80, 80, 80, 80), room = 201, more = 40, hairline = 1))
        assertEquals(1, editMenuFit(listOf(500, 50), room = 200, more = 40, hairline = 1))
    }

    @Test
    fun aPhonesMenu_expandsIntoAPhonesMenu_andATabletsIntoATablets() {
        assertSame(QuvenGlassMenuMetrics.Phone, EditMenuMetrics.Phone.expanded)
        assertEquals(QuvenGlassMenuMetrics.Tablet.copy(width = 236.dp), EditMenuMetrics.Tablet.expanded)
    }

    @Test
    fun theToolbar_knowsTheClipboardsActions_byTheirKeys() {
        val toolbar = GlassTextToolbar()

        toolbar.showMenu(Rect.Zero, onCopyRequested = {}, onPasteRequested = {}, onCutRequested = {}, onSelectAllRequested = {})

        assertEquals(listOf(EditKind.Cut, EditKind.Copy, EditKind.Paste, EditKind.SelectAll), toolbar.shown?.actions?.map { it.kind })
        assertEquals(EditKind.Paste, editKindOf(TextContextMenuKeys.PasteKey))
        assertEquals(EditKind.Other, editKindOf(Any()))
    }

    @Test
    fun theMenu_standsWhereTheBarsAndTheKeyboardLeaveMoreRoom_asReadOnAnIphoneAndAnIpad() {
        val iphoneTyping = 68f..570f
        assertEquals("the lower room is larger", Below, sideOf(field = 290f, iphoneTyping))
        assertEquals("the upper one is", Above, sideOf(field = 300f, iphoneTyping))
        assertEquals("with no keyboard", Below, sideOf(field = 430f, 68f..878f))
        assertEquals("with no keyboard", Above, sideOf(field = 560f, 68f..878f))
        val ipadTyping = 0f..398f
        assertEquals(Below, sideOf(field = 165f, ipadTyping))
        assertEquals(Above, sideOf(field = 175f, ipadTyping))
    }

    // On which side of a word in a field 34 tall that begins at a height the menu stands: how far its top is from the word's.
    private fun sideOf(field: Float, clear: ClosedFloatingPointRange<Float>): Float {
        val word = Rect(32f, field + 6f, 80f, field + 28f)
        val place = EditMenuPlace(word, Offset.Zero, IntSize(420, 912), clear, gap = 14f, margin = 8, favour = 20f)
        return place.beside(Size(300f, 44f)).y - word.top
    }

    @Test
    fun everyGlyph_standsAtTheSizeOfAMenusGlyph() {
        listOf(EditGlyphs.Cut, EditGlyphs.Copy, EditGlyphs.Paste, EditGlyphs.SelectAll, EditGlyphs.Autofill).forEach { glyph ->
            assertEquals(glyph.name, 24.dp, glyph.defaultWidth)
            assertEquals(glyph.name, 24.dp, glyph.defaultHeight)
        }
    }

    @Test
    fun theToolbar_ordersItsActionsAsTheSystemDoes_andHidesWithNone() {
        val toolbar = GlassTextToolbar()

        toolbar.showMenu(Rect.Zero, onCopyRequested = {}, onPasteRequested = {}, onCutRequested = {}, onSelectAllRequested = {})

        assertEquals(listOf("Cut", "Copy", "Paste", "Select All"), toolbar.shown?.actions?.map { it.label })
        assertEquals(TextToolbarStatus.Shown, toolbar.status)
        toolbar.showMenu(Rect.Zero, null, null, null, null)
        assertNull(toolbar.shown)
    }

    @Test
    fun theProvider_holdsTheMenuUntilItIsClosed() = runTest {
        val provider = GlassTextContextMenuProvider()
        val asked = AskedMenu()

        val showing = launch { provider.showTextContextMenu(asked) }
        runCurrent()
        assertSame(asked, provider.shown)

        provider.close()
        runCurrent()
        assertNull(provider.shown)
        assertTrue(showing.isCompleted)
    }

    private class AskedMenu : TextContextMenuDataProvider {
        override fun position(destinationCoordinates: LayoutCoordinates): Offset = Offset.Zero

        override fun contentBounds(destinationCoordinates: LayoutCoordinates): Rect = Rect.Zero

        override fun data(): TextContextMenuData = TextContextMenuData(emptyList())
    }

    private companion object {
        const val Above = -58f
        const val Below = 36f
    }
}
