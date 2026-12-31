package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class OpeningStageTest {

    @Test
    fun theRoom_isAsFarFromASideAsTheCameraWhereThatTakesMore_asOnAnIphoneOnItsSide() {
        val stage = stageWith(room = Rect(68f, 0f, 844f, 399f))

        assertEquals("the camera takes more", Rect(68f, 0f, 844f, 399f), stage.roomOffTheSides(27.dp))
        assertEquals("the inset does", Rect(90f, 0f, 822f, 399f), stage.roomOffTheSides(90.dp))
    }

    @Test
    fun aLowWindow_standsTheMenuAtTheSideOfItsCard_asAnIphoneOnItsSideDoes() {
        val stage = stageWith(room = Rect(68f, 0f, 844f, 399f))
        val layout = LiftedLayout.of(stage, Unit)
        val card = Rect(68f, 20f, 238f, 246f)

        assertEquals(LiftedLayout.SideBySide, layout)
        assertEquals("20 pt inside the window, and off the camera", Rect(68f, 20f, 844f, 399f), layout.roomFor(stage, Unit))
        assertEquals("after it, level with its top", IntOffset(258, 20), layout.placement.around(card).place(Menu, IntRect.Zero, stage.size, Unit))
        assertEquals("before it, where it does not fit after", IntOffset(380, 20), layout.placement.around(card.translate(582f, 0f)).place(Menu, IntRect.Zero, stage.size, Unit))
        assertEquals("the card has the whole room", 379f, layout.heightOfCard(379f, Unit), 0f)
    }

    @Test
    fun aPhoneHeldUpright_standsTheMenuUnderItsCard() {
        val stage = stageWith(room = Rect(0f, 68f, 420f, 878f), size = IntSize(420, 912))

        assertEquals(LiftedLayout.Stacked, LiftedLayout.of(stage, Unit))
        assertEquals("the menu keeps its own", 810f - 22f - 176f, LiftedLayout.Stacked.heightOfCard(810f, Unit), 0f)
    }

    private fun stageWith(room: Rect, size: IntSize = IntSize(912, 420)): OpeningStage {
        val look = OpeningLook(QuvenGlassStyle.Standard, QuvenGlassMenuMetrics.Phone, QuvenGlassMenuColors(), TextStyle.Default, backdrop = null, reduceMotion = false)
        return OpeningStage(Offset.Zero, size, room, Unit, look, Modifier)
    }

    private companion object {
        val Unit = Density(1f)
        val Menu = IntSize(250, 145)
    }
}
