package net.pryzma.shader.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import com.mojang.renderpearl.backend.opengl.VertexArray;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.mixinterface.GlProgramBindings;
import net.pryzma.shader.mixinterface.GlRenderPipelineAccess;
import net.pryzma.shader.pipeline.programs.PrProgram;
import net.pryzma.shader.shadows.ShadowRenderingState;
import org.lwjgl.opengl.GL46C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlRenderPipeline.class)
public class MixinGlRenderPipeline implements GlRenderPipelineAccess {
	@Shadow
	@Final
	private GlProgram program;
	@Unique
	private BackendRenderPipeline.CreateInfo createInfo;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void pryzma$setCreateInfo(GlDevice device, BackendRenderPipeline.CreateInfo createInfo, GlProgram program, VertexArray vertexArray, CallbackInfo ci) {
		this.createInfo = createInfo;
	}

	@Override
	public BackendRenderPipeline.CreateInfo getCreateInfo() {
		return this.createInfo;
	}

	@WrapOperation(method = "bind", at = @At(value = "FIELD", target = "Lcom/mojang/renderpearl/backend/opengl/GlRenderPipeline;cull:Z"))
	private boolean pryzma$redirectCull(GlRenderPipeline instance, Operation<Boolean> original) {
		return !ShadowRenderingState.areShadowsCurrentlyBeingRendered() && original.call(instance);
	}

	@WrapOperation(method = "bind", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_depthFunc(I)V"))
	private void pryzma$pass(int compareOp, Operation<Void> original) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			original.call(switch (compareOp) {
				case GL46C.GL_ALWAYS -> 519;
				case GL46C.GL_LESS -> GL46C.GL_GREATER;
				case GL46C.GL_LEQUAL -> GL46C.GL_GEQUAL;
				case GL46C.GL_EQUAL -> 514;
				case GL46C.GL_NOTEQUAL -> 517;
				case GL46C.GL_GEQUAL -> GL46C.GL_LEQUAL;
				case GL46C.GL_GREATER -> GL46C.GL_LESS;
				case GL46C.GL_NEVER -> 512;
				default -> throw new IllegalStateException("Unexpected value: " + compareOp);
			});
		} else {
			original.call(compareOp);
		}
	}

	@WrapOperation(method = "bind", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_enableBlend(I)V"))
	private void pryzma$enableBlend(int index, Operation<Void> original) {
		if (this.program instanceof PrProgram && this.createInfo.colorTargetStates().size() == 1) {
			ShaderRenderSystem.enableBlend();
		} else {
			original.call(index);
		}
	}

	@WrapOperation(method = "bind", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_disableBlend(I)V"))
	private void pryzma$disableBlend(int index, Operation<Void> original) {
		if (this.program instanceof PrProgram && this.createInfo.colorTargetStates().size() == 1) {
			ShaderRenderSystem.disableBlend();
		} else {
			original.call(index);
		}
	}

	@Inject(method = "bind", at = @At("RETURN"))
	private void pryzma$bind(CallbackInfo ci) {
		if (this.program instanceof PrProgram prProgram) {
			((GlProgramBindings) this.program).pryzma$setupBindings(this.createInfo.uniforms(), this.createInfo.pushConstantsSize());
			prProgram.pryzma$setupState(this.createInfo.uniforms());
		}
	}
}
