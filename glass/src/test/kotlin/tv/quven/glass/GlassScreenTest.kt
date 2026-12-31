package tv.quven.glass

import android.app.Application
import android.content.res.Configuration
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class GlassScreenTest {

    @Test
    fun aScreen_isATabletsFromSixHundredOn_andOnItsSideWhereItIsWider() {
        fun screen(shorter: Int, way: Int) = GlassScreen.of(Configuration().apply { smallestScreenWidthDp = shorter; orientation = way })

        assertEquals(GlassScreen(isOnItsSide = false, isTablet = false), screen(420, Configuration.ORIENTATION_PORTRAIT))
        assertEquals(GlassScreen(isOnItsSide = true, isTablet = false), screen(540, Configuration.ORIENTATION_LANDSCAPE))
        assertEquals(GlassScreen(isOnItsSide = true, isTablet = true), screen(820, Configuration.ORIENTATION_LANDSCAPE))
    }

    @Test
    fun aTabletsRims_areLessLitThanAPhones() {
        val rims = listOf(QuvenGlassStyle.Standard, QuvenGlassStyle.Standard.forPanels(), QuvenGlassStyle.Standard.forMenus()).map { it.rim }

        assertEquals("a control's, a panel's and a menu's", listOf(1f, 0.86f, 0.86f), rims.map { it.shinesOn(GlassScreen()) })
        assertEquals("a menu's least of all", listOf(0.78f, 0.86f * 0.78f, 0.86f * 0.6f), rims.map { it.shinesOn(GlassScreen(isTablet = true)) })
    }

    @Test
    fun aHeldLensHasAWiderLine_andWiderStillOnATablet() {
        val lens = GlassLensThumb.LensMaterial.rim
        val phone = GlassScreen()
        val tablet = GlassScreen(isTablet = true)

        assertEquals(0.5.dp, QuvenGlassRim.Frosted.lineOn(phone))
        assertEquals("glass at rest has one line on every screen", QuvenGlassRim.Frosted.lineOn(phone), QuvenGlassRim.Frosted.lineOn(tablet))
        assertEquals(0.6.dp, lens.lineOn(phone))
        assertEquals(1.dp, lens.lineOn(tablet))
    }
}
