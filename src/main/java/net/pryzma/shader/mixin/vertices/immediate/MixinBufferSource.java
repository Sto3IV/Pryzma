package net.pryzma.shader.mixin.vertices.immediate;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.pryzma.shader.vertices.ImmediateState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Disables extended vertex format outside level rendering for StagedVertexBuffer draws.
 */
@Mixin(StagedVertexBuffer.class)
public class MixinBufferSource {
	@WrapMethod(method = "getVertexBuilder")
	private VertexConsumer pryzma$redirectBegin(StagedVertexBuffer.Draw draw, Operation<VertexConsumer> original) {
		ImmediateState.skipExtension.set(pryzma$notRenderingLevel());
		VertexConsumer builder = original.call(draw);
		ImmediateState.skipExtension.set(false);
		return builder;
	}

	@Inject(method = "upload", at = @At(value = "HEAD"))
	private void pryzma$beforeFlushBuffer(CallbackInfo ci) {
		if (pryzma$notRenderingLevel()) {
			ImmediateState.renderWithExtendedVertexFormat = false;
		}
	}

	@Inject(method = "upload", at = @At(value = "RETURN"))
	private void pryzma$afterFlushBuffer(CallbackInfo ci) {
		if (pryzma$notRenderingLevel()) {
			ImmediateState.renderWithExtendedVertexFormat = true;
		}
	}

	@Unique
	private boolean pryzma$notRenderingLevel() {
		return !ImmediateState.isRenderingLevel;
	}
}
