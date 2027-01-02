package tv.quven.glass

import android.app.Application
import android.graphics.RuntimeShader
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34])
class LiquidGlassShaderBuildTest {

    // A program that does not build fails nothing else.
    @Test
    fun everyFormOfTheGlassProgram_builds() {
        LiquidGlassForm.entries.forEach { form -> RuntimeShader(inTestRuntime(form.source)) }
    }

    @Test
    fun theLensOfWhatLiesInGlass_builds() {
        RuntimeShader(inTestRuntime(ContentLensSource))
    }

    // The test runtime's SkSL predates `shader.eval`, which it still spells `sample(shader, ...)`.
    private fun inTestRuntime(source: String): String = Regex("""(\w+)\.eval\(""").replace(source) { "sample(${it.groupValues[1]}, " }
}
