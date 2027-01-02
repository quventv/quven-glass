package tv.quven.glass

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34], qualifiers = "w400dp-h300dp")
class QuvenGlassToolbarGroupTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aGroup_isACircleForOneButton_andStandsMoreFiftyFourApart() {
        assertEquals(44.dp, groupWidth(1))
        assertEquals(101.dp, groupWidth(2))
        assertEquals(155.dp, groupWidth(3))
    }

    @Test
    fun aMenu_leavesTheMiddleOfItsOwnButton() {
        assertEquals(0.5f, placeInGroup(0, 1), 1e-5f)
        assertEquals(23.5f, placeInGroup(0, 2) * 101f, 0.01f)
        assertEquals(77.5f, placeInGroup(1, 2) * 101f, 0.01f)
    }

    @Test
    fun aGroupAtTheFoot_hasLargerButtons_asFarApart() {
        assertEquals(48.dp, groupWidth(1, QuvenGlassToolbarPlace.Foot))
        assertEquals(159.dp, groupWidth(3, QuvenGlassToolbarPlace.Foot))
    }

    @Test
    fun toolbarItems_growAsGlassButtons_andLightAroundTheFinger_evenOverBlack() {
        val material = QuvenGlassStyle.Standard.forToolbarItems()

        assertEquals(QuvenGlassStyle.Standard.forButtons().copy(touchLightSpread = 43.dp), material)
        assertTrue(material.touchLight > 0f)
    }

    @Test
    fun eachButton_answersItsOwnPress_andStandsAsFarFromItsEndAsTheOther() {
        var pressed = ""
        val glyph = ColorPainter(Color.White)
        compose.setGlassContent {
            QuvenGlassToolbarGroup(
                listOf(QuvenGlassToolbarItem(glyph, "Share") { pressed = "Share" }, QuvenGlassToolbarItem(glyph, "Favorite") { pressed = "Favorite" }),
                backdrop = null,
            )
        }

        compose.onNodeWithContentDescription("Favorite").performClick()

        compose.runOnIdle { assertEquals("Favorite", pressed) }
        val share = compose.onNodeWithContentDescription("Share").getUnclippedBoundsInRoot()
        val favorite = compose.onNodeWithContentDescription("Favorite").getUnclippedBoundsInRoot()
        assertEquals(44f, (share.right - share.left).value, 0.01f)
        assertEquals(54f, (favorite.left - share.left).value, 1f)
        assertEquals(share.left.value, 101f - favorite.right.value, 1f)
    }

    @Test
    fun aMenuOfTheGroup_opens_andLeavesTheOtherButtonsToTheirOwnPresses() {
        var pressed = 0
        val glyph = ColorPainter(Color.White)
        compose.setMenuContent {
            QuvenGlassToolbarGroup(
                listOf(QuvenGlassToolbarMenu(glyph, "Day") { QuvenGlassMenuItem("Monday", onClick = {}) }, QuvenGlassToolbarItem(glyph, "Favorite") { pressed++ }),
                backdrop = null,
            )
        }
        compose.onNodeWithContentDescription("Favorite").performClick()
        compose.onNodeWithText("Monday").assertDoesNotExist()

        compose.onNodeWithContentDescription("Day").performClick()

        compose.onNodeWithText("Monday").assertIsDisplayed().performClick()
        compose.onNodeWithText("Monday").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, pressed) }
    }
}
