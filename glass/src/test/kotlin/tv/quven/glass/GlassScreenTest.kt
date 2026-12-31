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
        assertEquals(1f, GlassScreen().rimShare, 0f)
        assertEquals(0.72f, GlassScreen(isTablet = true).rimShare, 0f)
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
