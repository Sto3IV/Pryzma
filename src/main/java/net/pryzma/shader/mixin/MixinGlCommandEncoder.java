package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.opengl.GlCommandEncoder;
import com.mojang.renderpearl.backend.opengl.GlRenderPass;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import net.pryzma.shader.PryzmaShaders;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlCommandEncoder.class)
public class MixinGlCommandEncoder {
	@Shadow
	@Nullable
	private GlRenderPipeline lastPipeline;

	@Inject(method = "setupDraw", at = @At(value = "FIELD", target = "Lcom/mojang/renderpearl/backend/opengl/GlCommandEncoder;lastPipeline:Lcom/mojang/renderpearl/backend/opengl/GlRenderPipeline;", opcode = Opcodes.GETFIELD))
	private void pryzma$bypassSetup(GlRenderPass glRenderPass, CallbackInfo cir) {
		if (PryzmaShaders.isPackInUseQuick()) {
			this.lastPipeline = null;
		}
	}
}
