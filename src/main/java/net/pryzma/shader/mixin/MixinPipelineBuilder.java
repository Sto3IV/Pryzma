package net.pryzma.shader.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import net.pryzma.shader.vertices.ImmediateState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;

@Mixin(PipelineBuilder.class)
public class MixinPipelineBuilder {
	@ModifyReturnValue(method = "compilePipeline", at = @At("RETURN"))
	private CompletableFuture<CompiledRenderPipeline.Pending> pryzma$useDeclaredVertexFormats(CompletableFuture<CompiledRenderPipeline.Pending> original) {
		return original.thenApply(inner -> () -> {
			boolean previous = ImmediateState.skipExtension.get();
			ImmediateState.skipExtension.set(true);
			try {
				return inner.finishCompile();
			} finally {
				ImmediateState.skipExtension.set(previous);
			}
		});
	}
}
