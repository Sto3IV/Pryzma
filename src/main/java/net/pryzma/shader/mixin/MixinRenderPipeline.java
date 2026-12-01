package net.pryzma.shader.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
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
	@Unique
	private List<VertexFormat> pryzma$cachedOriginalList;
	@Unique
	private VertexFormat pryzma$cachedSlot0;
	@Unique
	private List<VertexFormat> pryzma$cachedReplacedList;

	@Unique
	private static boolean pryzma$shouldReplaceFormat() {
		return PryzmaShaders.isPackInUseQuick()
			&& ImmediateState.isRenderingLevel
			&& RenderSystem.isOnRenderThread()
			&& !ImmediateState.skipExtension.get();
	}

	@Inject(method = "getVertexFormatBinding", at = @At("RETURN"), cancellable = true)
	private void pryzma$change(CallbackInfoReturnable<VertexFormat> cir) {
		if (pryzma$shouldReplaceFormat()) {
			VertexFormat vf = cir.getReturnValue();
			RenderPipeline self = (RenderPipeline) (Object) this;
			if (Objects.equals(vf, DefaultVertexFormat.BLOCK)) {
				cir.setReturnValue(ShaderVertexFormats.TERRAIN);
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)) {
				cir.setReturnValue(ShaderVertexFormats.GLYPH);
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_COLOR) && self == RenderPipelines.TEXT_SEE_THROUGH) {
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
		if (pryzma$shouldReplaceFormat()) {
			List<VertexFormat> list = cir.getReturnValue();
			if (list.isEmpty()) {
				return;
			}
			VertexFormat vf = list.get(0);
			RenderPipeline self = (RenderPipeline) (Object) this;
			if (Objects.equals(vf, DefaultVertexFormat.BLOCK)) {
				cir.setReturnValue(pryzma$replaceSlot0Cached(list, ShaderVertexFormats.TERRAIN));
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)) {
				cir.setReturnValue(pryzma$replaceSlot0Cached(list, ShaderVertexFormats.GLYPH));
			} else if (Objects.equals(vf, DefaultVertexFormat.POSITION_TEX_COLOR) && self == RenderPipelines.TEXT_SEE_THROUGH) {
				cir.setReturnValue(pryzma$replaceSlot0Cached(list, ShaderVertexFormats.GLYPH));
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY)) {
				cir.setReturnValue(pryzma$replaceSlot0Cached(list, ShaderVertexFormats.ENTITY));
			} else if (Objects.equals(vf, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)) {
				cir.setReturnValue(pryzma$replaceSlot0Cached(list, ShaderVertexFormats.ENTITY_GLINT_SPECIAL));
			}
		}
	}

	@Unique
	private List<VertexFormat> pryzma$replaceSlot0Cached(List<VertexFormat> list, VertexFormat slot0) {
		if (this.pryzma$cachedOriginalList == list && this.pryzma$cachedSlot0 == slot0 && this.pryzma$cachedReplacedList != null) {
			return this.pryzma$cachedReplacedList;
		}
		List<VertexFormat> replaced;
		if (list.size() == 1) {
			replaced = List.of(slot0);
		} else {
			List<VertexFormat> copy = new java.util.ArrayList<>(list);
			copy.set(0, slot0);
			replaced = java.util.Collections.unmodifiableList(copy);
		}
		this.pryzma$cachedOriginalList = list;
		this.pryzma$cachedSlot0 = slot0;
		this.pryzma$cachedReplacedList = replaced;
		return replaced;
	}
}
