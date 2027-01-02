package tv.quven.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isUnspecified
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuvenGlassBackdropTest {

    private val backdrop = QuvenGlassBackdrop()

    @Test
    fun aPointOfTheRoot_isFoundInWhatTheSourceRecorded_howeverLargeTheSourceShows() {
        backdrop.place(Offset(20f, 10f))
        assertEquals(Offset(100f, 30f), backdrop.toSource(Offset(120f, 40f)))

        backdrop.place(Offset(20f, 10f), scale = 1.25f)
        assertEquals(Offset(80f, 24f), backdrop.toSource(Offset(120f, 40f)))
    }

    @Test
    fun aSourceNotPlacedYet_holdsNoPoint() {
        assertTrue(backdrop.toSource(Offset.Zero).isUnspecified)
        backdrop.place(Offset.Zero)
        assertTrue(backdrop.toSource(Offset.Unspecified).isUnspecified)
    }

    @Test
    fun whoeverReadsTheSource_isTold_whenItMovesOrGrows_andNotOtherwise() {
        var told = 0
        backdrop.addReader { told++ }

        backdrop.place(Offset(1f, 1f))
        backdrop.place(Offset(1f, 1f), scale = 1.1f)
        backdrop.place(Offset(1f, 1f), scale = 1.1f)

        assertEquals(2, told)
    }
}
