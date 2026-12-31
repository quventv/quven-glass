package tv.quven.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassShaderContractTest {

    @Test
    fun theMirroredPage_isRecordedAsFarAsTheProgramReadsIt() {
        val mirrored = LiquidGlassForm.Joined.source.substringAfter("half3 mirroredAt(").substringBefore("\n}")
        val read = Regex("""out1 \* ([\d.]+)""").findAll(mirrored).map { it.groupValues[1].toFloat() }.toList()

        assertTrue("the program mirrors nothing", read.isNotEmpty())
        assertTrue("$read reach past $MirrorMargin", read.max() < MirrorMargin.value)
    }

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

    // The tests' Skia takes words a phone's refuses, where the glass then falls back to its static material with nothing else failing.
    @Test
    fun noForm_usesAWordTheShadingLanguageReserves() {
        LiquidGlassForm.entries.forEach { form ->
            val words = Regex("""[A-Za-z_]\w*""").findAll(form.source.replace(Regex("//.*"), "")).map { it.value }.toSet()

            assertEquals("in the form $form", emptySet<String>(), words intersect ReservedWords)
        }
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

    private companion object {
        // The words GLSL ES 1.00 and 3.00 keep for later, which SkSL refuses as names.
        val ReservedWords: Set<String> = """
            asm atomic_uint attribute buffer active cast class coherent common double enum extern external filter fixed flat fvec2 fvec3 fvec4 goto
            hvec2 hvec3 hvec4 image1D image2D image3D imageBuffer imageCube input interface invariant iimage2D uimage2D long namespace noinline
            output packed partition patch precise public readonly resource restrict sample sampler1D sampler3DRect shared short sizeof static
            subroutine superp template this typedef union unsigned using varying volatile writeonly
        """.trim().split(Regex("""\s+""")).toSet()
    }
}
