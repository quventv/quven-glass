package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassShaderContractTest {

    @Test
    fun everyUniformTheBinderSets_isDeclaredWithTheFloatsItIsGiven() {
        val wanted = LiquidGlassUniform.entries.associate { it.uniform to it.floats } + (LiquidGlassContent to 0)

        LiquidGlassForm.entries.forEach { form -> assertEquals("in the form $form", wanted, declaredIn(form.source)) }
    }

    @Test
    fun theArraysHoldAsManySurfacesAsAContainerDraws() {
        assertEquals(4 * MaxGlassSurfaces, declaredIn(LiquidGlassForm.Joined.source).getValue("shapeRect"))
        assertTrue(LiquidGlassForm.Joined.source.contains("i < $MaxGlassSurfaces;"))
    }

    private fun declaredIn(source: String): Map<String, Int> = Regex("""uniform\s+(\w+)\s+(\w+)\s*(?:\[(\d+)])?\s*;""")
        .findAll(source)
        .associate { match ->
            val (type, name, count) = match.destructured
            name to floatsOf(type) * (count.toIntOrNull() ?: 1)
        }

    private fun floatsOf(type: String): Int = when (type) {
        "float" -> 1
        "float2" -> 2
        "float3" -> 3
        "float4", "half4" -> 4
        "int", "shader" -> 0
        else -> error("The binder cannot set a uniform of type $type.")
    }
}
