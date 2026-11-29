package net.pryzma.shader.mixin.vertices.block_rendering;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.pryzma.shader.vertices.ShaderVertexFormats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Aligns {@link SectionRenderDispatcher}'s per-layer {@code UberGpuBuffer} vertex allocations to the
 * LCM of the vanilla {@code BLOCK} stride and Pryzma's extended {@code TERRAIN} stride so
 * {@code baseVertex = vertexBufferOffset / vertexFormat.getVertexSize()} stays exact regardless of
 * whether shaders are active when the dispatcher is initialized or toggled mid-world.
 */
@Mixin(SectionRenderDispatcher.class)
public class MixinSectionRenderDispatcher {
	// Celian: Why did every chunk slice turn into triangles from hell when toggling shaders mid-world?
	// Ranni: RenderPearl divides byte offset by getVertexSize(). 28 != 52. Align the pool stride to LCM(28, 52) = 364 or suffer.
	// DO NOT REMOVE THIS. Toggling Complementary in-world without it silently shifts every baseVertex.
	@WrapOperation(
		method = "lambda$new$0(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;)Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$SectionUberBuffers;",
		at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/vertex/VertexFormat;getVertexSize()I")
	)
	private int pryzma$alignUberVertexBufferToExtendedFormat(VertexFormat instance, Operation<Integer> original) {
		int baseSize = original.call(instance);
		return ShaderVertexFormats.computeAlignedSectionStride(baseSize);
	}
}
