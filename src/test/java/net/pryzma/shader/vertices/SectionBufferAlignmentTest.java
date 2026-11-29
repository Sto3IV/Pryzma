package net.pryzma.shader.vertices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import org.junit.jupiter.api.Test;

/**
 * Verifies that chunk {@code UberGpuBuffer} vertex allocation strides satisfy the divisibility
 * invariant {@code offset % activeStride == 0} across both vanilla {@code BLOCK} rendering and
 * shader-extended {@link ShaderVertexFormats#TERRAIN} rendering.
 */
class SectionBufferAlignmentTest {
    @Test
    void alignedSectionStrideDividesBothVanillaAndShaderTerrainFormats() {
        int vanillaStride = DefaultVertexFormat.BLOCK.getVertexSize();
        int shaderStride = ShaderVertexFormats.TERRAIN.getVertexSize();
        int alignedFromVanilla = ShaderVertexFormats.computeAlignedSectionStride(vanillaStride);
        int alignedFromShader = ShaderVertexFormats.computeAlignedSectionStride(shaderStride);

        assertEquals(28, vanillaStride, "vanilla BLOCK stride baseline");
        assertEquals(52, shaderStride, "shader TERRAIN stride baseline");
        assertEquals(364, alignedFromVanilla, "LCM(28, 52) must be 364 bytes");
        assertEquals(alignedFromVanilla, alignedFromShader,
                "alignment must stay invariant even if initialized while shaders are active");

        for (int allocationIndex = 0; allocationIndex <= 64; allocationIndex++) {
            long offset = (long) allocationIndex * alignedFromVanilla;
            assertEquals(0L, offset % vanillaStride,
                    "offset " + offset + " must divide evenly by vanilla BLOCK stride");
            assertEquals(0L, offset % shaderStride,
                    "offset " + offset + " must divide evenly by shader TERRAIN stride");
        }
    }

    @Test
    void lcmHandlesCoprimeEqualMultipleAndNonPositiveInputs() {
        assertEquals(364, ShaderVertexFormats.lcm(28, 52));
        assertEquals(364, ShaderVertexFormats.lcm(52, 28));
        assertEquals(52, ShaderVertexFormats.lcm(52, 52));
        assertEquals(56, ShaderVertexFormats.lcm(28, 56));
        assertTrue(ShaderVertexFormats.lcm(28, 52) % 28 == 0);
        assertTrue(ShaderVertexFormats.lcm(28, 52) % 52 == 0);
        assertEquals(52, ShaderVertexFormats.lcm(0, 52));
        assertEquals(28, ShaderVertexFormats.lcm(28, -4));
    }
}
