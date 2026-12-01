package net.pryzma.shader.mixin;

import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.renderpearl.backend.opengl.GlCommandEncoder;
import com.mojang.renderpearl.backend.opengl.GlRenderPass;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.gl.blending.BlendModeOverride;
import net.pryzma.shader.gl.blending.DepthColorStorage;
import net.pryzma.shader.mixinterface.RenderPassInterface;
import net.pryzma.shader.pipeline.programs.ExtendedShader;
import net.pryzma.shader.pipeline.programs.PrProgram;
import net.pryzma.shader.shadows.ShadowRenderer;
import net.pryzma.shader.shadows.ShadowRenderingState;
import net.pryzma.shader.vertices.ImmediateState;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL46C;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(GlCommandEncoder.class)
public class MixinGlCommandEncoder {
	@Shadow
	@Nullable
	private GlRenderPipeline lastPipeline;

	@Unique
	private int tempFBO;

	@Unique
	private final List<PrProgram> programsToClear = new ArrayList<>();

	@Redirect(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_viewport(IIII)V"))
	private void pryzma$changeViewport(int i, int j, int k, int l) {
		if (!ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			GlStateManager._viewport(i, j, k, l);
		}
	}

	@Redirect(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_scissorBox(IIII)V"))
	private void pryzma$changeScissorBox(int i, int j, int k, int l) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			GlStateManager._scissorBox(0, 0, ShadowRenderer.RESOLUTION, ShadowRenderer.RESOLUTION);
		} else {
			GlStateManager._scissorBox(i, j, k, l);
		}
	}

	@Redirect(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/ScissorState;enable(IIII)V"))
	private void pryzma$changeScissorState(ScissorState instance, int x, int y, int width, int height) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			instance.enable(0, 0, ShadowRenderer.RESOLUTION, ShadowRenderer.RESOLUTION);
		} else {
			instance.enable(x, y, width, height);
		}
	}

	@Redirect(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindFramebuffer(II)V"))
	private void pryzma$changeFramebuffer(int i, int j) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered() || ImmediateState.safeToMultiply) {
			this.tempFBO = j;
		} else {
			GlStateManager._glBindFramebuffer(i, j);
		}
	}

	@Redirect(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
	private void pryzma$changeDrawBuffers(int[] buffers) {
		if (!ShadowRenderingState.areShadowsCurrentlyBeingRendered() && !ImmediateState.safeToMultiply) {
			GL33C.glDrawBuffers(buffers);
		}
	}

	@Inject(method = "setupDraw", at = @At(value = "FIELD", target = "Lcom/mojang/renderpearl/backend/opengl/GlCommandEncoder;lastPipeline:Lcom/mojang/renderpearl/backend/opengl/GlRenderPipeline;", opcode = Opcodes.GETFIELD), cancellable = true)
	private void pryzma$bypassSetup(GlRenderPass glRenderPass, CallbackInfo cir) {
		DepthColorStorage.unlockDepthColor();

		if (ImmediateState.safeToMultiply && !(glRenderPass.pipeline.program() instanceof ExtendedShader)) {
			GlStateManager._glBindFramebuffer(GL46C.GL_FRAMEBUFFER, tempFBO);
		}

		if (((RenderPassInterface) glRenderPass).pryzma$getCustomPass() != null) {
			this.lastPipeline = null;
			cir.cancel();

			BlendModeOverride.restore();
			ShaderRenderSystem.disableBlend();
			ShaderRenderSystem.unbindAllSamplers();
			((RenderPassInterface) glRenderPass).pryzma$getCustomPass().setupState();

			if (glRenderPass.isScissorEnabled()) {
				GlStateManager._enableScissorTest();
				GlStateManager._scissorBox(glRenderPass.getScissorX(), glRenderPass.getScissorY(), glRenderPass.getScissorWidth(), glRenderPass.getScissorHeight());
			} else {
				GlStateManager._disableScissorTest();
			}

			GlStateManager._disableDepthTest();
			GlStateManager._depthMask(false);
			GlStateManager._disablePolygonOffset();
			GlStateManager._disableCull();
			GlStateManager._colorMask(15);
		}
		// Celian: Can we stop nuking GlCommandEncoder.lastPipeline on every consecutive terrain draw?
		// Ranni: Only if you remember to refresh inverse ModelView/Proj matrices before returning, otherwise half the world forgets how to project shadows.
		if (glRenderPass.pipeline != null && glRenderPass.pipeline.program() instanceof PrProgram prProgram) {
			if (!prProgram.pryzma$isSetUp()) {
				this.lastPipeline = null;
			} else if (this.lastPipeline == glRenderPass.pipeline) {
				prProgram.pryzma$refreshMatrices();
			}
			((RenderPassInterface) glRenderPass).pryzma$skipNullUniforms();
		} else if (PryzmaShaders.isPackInUseQuick()) {
			this.lastPipeline = null;
		}
		if (glRenderPass.pipeline != null && glRenderPass.pipeline.program() instanceof ExtendedShader shader) {
			ImmediateState.usingTessellation = shader.usesTessellation();
		}
	}

	@Redirect(method = "setupDraw", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glBindSampler(II)V"))
	private void pryzma$trackExternalSampler(int unit, int sampler) {
		GL33C.glBindSampler(unit, sampler);
		ShaderRenderSystem.onExternalSamplerBound(unit, sampler);
	}

	@Inject(method = "setupDraw", at = @At("RETURN"))
	private void pryzma$trackProgram(GlRenderPass glRenderPass, CallbackInfo ci) {
		if (glRenderPass.pipeline.program() instanceof PrProgram prProgram && !this.programsToClear.contains(prProgram)) {
			this.programsToClear.add(prProgram);
		}
	}

	@Inject(method = "submitRenderPass", at = @At("HEAD"))
	private void pryzma$clearState(CallbackInfo ci) {
		int count = programsToClear.size();
		if (count > 0) {
			for (int i = 0; i < count; i++) {
				programsToClear.get(i).pryzma$clearState();
			}
			programsToClear.clear();
			this.lastPipeline = null;
		}
	}

	@ModifyArg(method = "executeDraws", index = 0, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;nglMultiDrawElementsBaseVertex(IJIJIJ)V"))
	private int pryzma$terrainTessShaderCompat(int mode) {
		if (mode == GL43C.GL_TRIANGLES && ImmediateState.usingTessellation) {
			mode = GL43C.GL_PATCHES;
		}
		return mode;
	}

	@ModifyArg(method = "executeDraw", index = 0, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawElementsInstancedBaseVertex(IIIJII)V"))
	private int pryzma$entityTessShaderCompat(int mode) {
		if (mode == GL43C.GL_TRIANGLES && ImmediateState.usingTessellation) {
			mode = GL43C.GL_PATCHES;
		}
		return mode;
	}
}
