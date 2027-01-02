package tv.quven.glass

import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/** The name of the uniform the content is bound to. */
private const val LensContent = "content"

/**
 * The AGSL program that bends the content lying inside glass at the edge of that glass, as the edge bends the page under it: `body` is the glass,
 * `radius` that of its corners and `bevel` the width of its edge and how far in its rim shows.
 */
internal const val ContentLensSource: String = """
uniform shader content;
uniform float4 body;
uniform float radius;
uniform float2 bevel;
$GlassOutlineSource
half4 main(float2 coord) {
    float3 edge = roundBox(coord, body, float4(radius));
    float depth = max(-edge.z, 0.0);
    return content.eval(depth < bevel.x ? coord - edge.xy * foldAt(depth, bevel) : coord);
}
"""

/** Represents the lens the edge of glass makes of the content that lies inside it. */
@RequiresApi(33)
internal object ContentLens {

    // Built once: an effect keeps the uniforms it was made with.
    private val program by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(ContentLensSource) }

    /**
     * Returns the effect that bends content at the edge of the glass it lies in.
     *
     * @param body The glass, in the content's own pixels.
     * @param radius The radius of its corners, in the same pixels.
     * @param width How wide its edge is, in the same pixels.
     * @param reach How far in the rim shows, in the same pixels.
     * @param inFront The effect the content wears first, such as its blur, or `null` for none.
     * @return The effect.
     */
    fun effect(body: Rect, radius: Float, width: Float, reach: Float, inFront: RenderEffect?): RenderEffect {
        program.setFloatUniform("body", body.left, body.top, body.right, body.bottom)
        program.setFloatUniform("radius", radius)
        program.setFloatUniform("bevel", width, reach)
        val lens = android.graphics.RenderEffect.createRuntimeShaderEffect(program, LensContent)
        return (if (inFront == null) lens else android.graphics.RenderEffect.createChainEffect(lens, inFront.asAndroidRenderEffect())).asComposeRenderEffect()
    }
}
