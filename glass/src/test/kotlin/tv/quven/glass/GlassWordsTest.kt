package tv.quven.glass

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class GlassWordsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun anEvenInk_keepsTheColoursOpacity_once() {
        val faint = TextStyle(color = Color.White.copy(alpha = 0.3f)).quvenEvenInk()

        assertNotNull(faint.brush)
        assertEquals(0.3f, faint.alpha, 0.01f)
        assertEquals(TextStyle(color = Color.White).quvenEvenInk().brush, faint.brush)
    }

    @Test
    fun aStyleWithoutAColour_isLeftAsItIs() {
        val plain = TextStyle(fontSize = 17.sp)

        assertSame(plain, plain.quvenEvenInk())
    }

    @Test
    fun aCentredWord_hasItsExactWidthAtTheMiddle_betweenTwoPixelsWhereThatFalls() {
        val style = TextStyle(color = Color.White, fontSize = 20.sp)
        var exact = 0
        compose.setGlassContent {
            exact = rememberTextMeasurer().measure("8", style.copy(textMotion = TextMotion.Animated)).size.width
            Column {
                Box(Modifier.size(45.dp)) { CentredWords("8", style) }
                Box(Modifier.size(46.dp)) { CentredWords("8", style) }
            }
        }

        val words = compose.onAllNodesWithText("8")

        assertEquals((45 - exact) / 2f, words[0].getUnclippedBoundsInRoot().left.value, 0.01f)
        assertEquals((46 - exact) / 2f, words[1].getUnclippedBoundsInRoot().left.value, 0.01f)
    }
}
