package net.pryzma.shader.mixin.vertices.immediate;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.vertices.ImmediateState;
import net.pryzma.shader.vertices.ShaderVertexFormats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderType.class)
public class MixinRenderType {
	@Inject(method = "format", at = @At("RETURN"), cancellable = true)
	private void pryzma$extendRenderTypeFormat(CallbackInfoReturnable<VertexFormat> cir) {
		if (PryzmaShaders.isPackInUseQuick() && ImmediateState.renderWithExtendedVertexFormat && ImmediateState.isRenderingLevel) {
			VertexFormat vf = cir.getReturnValue();
			if (vf.equals(DefaultVertexFormat.BLOCK)) {
				cir.setReturnValue(ShaderVertexFormats.TERRAIN);
			} else if (vf.equals(DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)) {
				cir.setReturnValue(ShaderVertexFormats.GLYPH);
			} else if (vf.equals(DefaultVertexFormat.ENTITY)) {
				cir.setReturnValue(ShaderVertexFormats.ENTITY);
			} else if (vf.equals(DefaultVertexFormat.ENTITY_GLINT_SPECIAL)) {
				cir.setReturnValue(ShaderVertexFormats.ENTITY_GLINT_SPECIAL);
			}
		}
	}
}
