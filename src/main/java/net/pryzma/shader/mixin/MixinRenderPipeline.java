package net.pryzma.shader.mixin;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.vertices.ImmediateState;
import net.pryzma.shader.vertices.ShaderVertexFormats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Objects;

@Mixin(RenderPipeline.class)
public class MixinRenderPipeline {
	@Inject(method = "getVertexFormatBinding", at = @At("RETURN"), cancellable = true)
	private void pryzma$change(CallbackInfoReturnable<VertexFormat> cir) {
		if (PryzmaShaders.isPackInUseQuick() && Thread.currentThread().getName().contains("Render") && ImmediateState.isRenderingLevel && !ImmediateState.skipExtension.get()) {
			VertexFormat vf = cir.getReturnValue();
			RenderPipeline self = (RenderPipeline) (Object) this;
			if (Objects.equals(vf, DefaultVertexFormat.BLOCK)) {
				cir.setReturnValue(ShaderVertexFormats.TERRAIN);
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)) {
				cir.setReturnValue(ShaderVertexFormats.GLYPH);
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_COLOR) && self.equals(RenderPipelines.TEXT_SEE_THROUGH)) {
				cir.setReturnValue(ShaderVertexFormats.GLYPH);
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY)) {
				cir.setReturnValue(ShaderVertexFormats.ENTITY);
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)) {
				cir.setReturnValue(ShaderVertexFormats.ENTITY_GLINT_SPECIAL);
			}
		}
	}

	@Inject(method = "getVertexFormatBindings", at = @At("RETURN"), cancellable = true)
	private void pryzma$change2(CallbackInfoReturnable<List<VertexFormat>> cir) {
		if (PryzmaShaders.isPackInUseQuick() && Thread.currentThread().getName().contains("Render") && ImmediateState.isRenderingLevel && !ImmediateState.skipExtension.get()) {
			List<VertexFormat> list = cir.getReturnValue();
			if (list.isEmpty()) {
				return;
			}
			VertexFormat vf = list.get(0);
			RenderPipeline self = (RenderPipeline) (Object) this;
			if (Objects.equals(vf, DefaultVertexFormat.BLOCK)) {
				cir.setReturnValue(pryzma$replaceSlot0(list, ShaderVertexFormats.TERRAIN));
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)) {
				cir.setReturnValue(pryzma$replaceSlot0(list, ShaderVertexFormats.GLYPH));
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_COLOR) && self.equals(RenderPipelines.TEXT_SEE_THROUGH)) {
				cir.setReturnValue(pryzma$replaceSlot0(list, ShaderVertexFormats.GLYPH));
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY)) {
				cir.setReturnValue(pryzma$replaceSlot0(list, ShaderVertexFormats.ENTITY));
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)) {
				cir.setReturnValue(pryzma$replaceSlot0(list, ShaderVertexFormats.ENTITY_GLINT_SPECIAL));
			}
		}
	}

	@Unique
	private static List<VertexFormat> pryzma$replaceSlot0(List<VertexFormat> list, VertexFormat slot0) {
		if (list.size() == 1) {
			return List.of(slot0);
		}
		List<VertexFormat> copy = new java.util.ArrayList<>(list);
		copy.set(0, slot0);
		return java.util.Collections.unmodifiableList(copy);
	}
}
