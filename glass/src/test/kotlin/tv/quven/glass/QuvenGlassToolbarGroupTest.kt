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
    fun aGroupAtTheFoot_hasLargerButtons_asFarApart() {
        assertEquals(48.dp, groupWidth(1, QuvenGlassToolbarPlace.Foot))
        assertEquals(159.dp, groupWidth(3, QuvenGlassToolbarPlace.Foot))
    }

    @Test
    fun toolbarItems_growAsGlassButtons_andLightAroundTheFinger_evenOverBlack() {
        val material = QuvenGlassStyle.Standard.forToolbarItems()

        assertEquals(16.dp, material.pressExpansion)
        assertEquals(0f, material.pressGlow)
        assertEquals(0f, material.pressLighten)
        assertEquals(0.5f, material.touchLight, 0.001f)
        assertEquals(0.11f, material.pressWhite, 0.001f)
        assertEquals(45.dp, material.touchLightSpread)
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
    fun aMenuOfTheGroup_opensOutOfTheWholeGroup_andLeavesItsButtonsToTheirOwnPresses() {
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
