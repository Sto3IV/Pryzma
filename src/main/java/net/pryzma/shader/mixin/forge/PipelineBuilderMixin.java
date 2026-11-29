package net.pryzma.shader.mixin.forge;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.pryzma.shader.pipeline.PrPipelines;
import net.pryzma.shader.platform.PipelineBuilderStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipeline.Builder.class)
public class PipelineBuilderMixin implements PipelineBuilderStorage {
	@Unique
	private RenderPipeline pipelineToCopy;

	@Override
	public void copyPipelineShaderFrom(RenderPipeline pipeline) {
		pipelineToCopy = pipeline;
	}

	@Inject(method = "build", at = @At("RETURN"))
	private void buildPipeline(CallbackInfoReturnable<RenderPipeline> cir) {
		if (pipelineToCopy != null) {
			PrPipelines.copyPipeline(pipelineToCopy, cir.getReturnValue());
		}
	}
}
