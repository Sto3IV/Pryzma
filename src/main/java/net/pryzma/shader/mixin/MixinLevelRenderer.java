package net.pryzma.shader.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.pathways.HandRenderer;
import net.pryzma.shader.pipeline.WorldRenderingPhase;
import net.pryzma.shader.pipeline.WorldRenderingPipeline;
import net.pryzma.shader.shadows.frustum.fallback.NonCullingFrustum;
import net.pryzma.shader.uniforms.CapturedRenderingState;
import net.pryzma.shader.uniforms.ShaderTimeUniforms;
import net.pryzma.shader.vertices.ImmediateState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL43C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
	@Shadow
	private net.minecraft.client.renderer.ViewArea viewArea;
	@Shadow
	@Final
	private LevelTargetBundle targets;
	@Shadow
	@Final
	private LevelRenderState levelRenderState;

	@Unique
	private WorldRenderingPipeline pipeline;

	@Unique
	private NonCullingFrustum overrideFrustum;

	@Unique
	private CameraRenderState currentCameraRenderState;


	@Inject(method = "repositionCamera", at = @At("HEAD"), cancellable = true)
	private void pryzma$guardRepositionCamera(CameraRenderState camera, CallbackInfo ci) {
		if (this.viewArea == null) {
			ci.cancel();
		}
	}
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pryzma$setupPipeline(GraphicsResourceAllocator allocator, boolean tick,
									CameraRenderState cameraRenderState, GpuBufferSlice bufferSlice,
									Vector4f clearColor, boolean bl, boolean bl2, CallbackInfo ci) {
		if (this.viewArea == null) {
			ci.cancel();
			return;
		}
		ImmediateState.isRenderingLevel = true;
		this.currentCameraRenderState = cameraRenderState;
		ShaderTimeUniforms.updateTime();
		CapturedRenderingState.INSTANCE.setGbufferModelView(cameraRenderState.viewRotationMatrix);
		CapturedRenderingState.INSTANCE.setGbufferProjection(net.pryzma.shader.helpers.MatrixUtils.undoRevZ(cameraRenderState.projectionMatrix));
		CapturedRenderingState.INSTANCE.setTickDelta(cameraRenderState.cameraEntityPartialTicks);
		ClientLevel level = Minecraft.getInstance().level;
		float time = (float) (level != null ? level.getGameTime() : 0L) + cameraRenderState.cameraEntityPartialTicks;
		CapturedRenderingState.INSTANCE.setCloudTime(time * 0.03F);

		pipeline = PryzmaShaders.getPipelineManager().preparePipeline(PryzmaShaders.getCurrentDimension());

		if (pipeline.shouldDisableFrustumCulling()) {
			this.overrideFrustum = new NonCullingFrustum();
			this.overrideFrustum.prepare(cameraRenderState.pos.x, cameraRenderState.pos.y, cameraRenderState.pos.z);
			cameraRenderState.cullFrustum = overrideFrustum;
		} else {
			this.overrideFrustum = null;
		}

		ShaderRenderSystem.backupAndDisableCullingState(pipeline.shouldDisableOcclusionCulling());

		if (PryzmaShaders.shouldActivateWireframe() && Minecraft.getInstance().isLocalServer()) {
			ShaderRenderSystem.setPolygonMode(GL43C.GL_LINE);
		}

		pipeline.beginLevelRendering();
		pipeline.setPhase(WorldRenderingPhase.NONE);
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V"))
	private void pryzma$renderTerrainShadows(GraphicsResourceAllocator allocator, boolean tick,
											CameraRenderState cameraRenderState, GpuBufferSlice bufferSlice,
											Vector4f clearColor, boolean bl, boolean bl2, CallbackInfo ci) {
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		pipeline.renderShadows((LevelRendererAccessor) this, camera);
	}

	@WrapOperation(method = "executeSolid", require = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Z)V"))
	private void pryzma$beginTerrainSolidLayer(ChunkSectionsToRender instance, ChunkSectionLayerGroup group, RenderPass renderPass, GpuSampler sampler, GpuTextureView atlas, boolean renderWireframeTerrain, Operation<Void> original) {
		if (pipeline != null) {
			pipeline.setPhase(group == ChunkSectionLayerGroup.TRANSLUCENT ? WorldRenderingPhase.TERRAIN_TRANSLUCENT : WorldRenderingPhase.TERRAIN_SOLID);
		}
		original.call(instance, group, renderPass, sampler, atlas, renderWireframeTerrain);
		if (pipeline != null) {
			pipeline.setPhase(WorldRenderingPhase.NONE);
		}
	}

	@WrapOperation(method = "executeClassicTransparency", require = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Z)V"))
	private void pryzma$beginTerrainTranslucentLayer(ChunkSectionsToRender instance, ChunkSectionLayerGroup group, RenderPass renderPass, GpuSampler sampler, GpuTextureView atlas, boolean renderWireframeTerrain, Operation<Void> original) {
		if (pipeline != null) {
			pipeline.setPhase(group == ChunkSectionLayerGroup.TRANSLUCENT ? WorldRenderingPhase.TERRAIN_TRANSLUCENT : WorldRenderingPhase.TERRAIN_SOLID);
		}
		original.call(instance, group, renderPass, sampler, atlas, renderWireframeTerrain);
		if (pipeline != null) {
			pipeline.setPhase(WorldRenderingPhase.NONE);
		}
	}

	@WrapOperation(method = "lambda$addMainPass$0", require = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
	private void pryzma$beginTranslucents(LevelRenderer instance, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame preparedFrame, RenderPass renderPass, Operation<Void> original, @Local(ordinal = 0) LocalRef<RenderPass> pass) {
		if (pipeline == null) {
			original.call(instance, chunkSectionsToRender, preparedFrame, renderPass);
			return;
		}
		RenderTarget main = this.targets.main.get();
		renderPass.close();

		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		CameraRenderState cameraRenderState = this.currentCameraRenderState != null ? this.currentCameraRenderState : this.levelRenderState.cameraRenderState;
		Matrix4f modelMatrix = cameraRenderState != null && cameraRenderState.viewRotationMatrix != null ? cameraRenderState.viewRotationMatrix : new Matrix4f();
		float tickDelta = cameraRenderState != null ? cameraRenderState.cameraEntityPartialTicks : 0.0f;

		pipeline.beginHand();
		HandRenderer.INSTANCE.renderSolid(modelMatrix, tickDelta, camera, cameraRenderState, Minecraft.getInstance().gameRenderer, pipeline);
		net.minecraft.util.profiling.Profiler.get().popPush("pryzma_pre_translucent");
		pipeline.beginTranslucents();

		RenderPass newPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
			() -> "main_translucent", main.getColorTextureView(), java.util.Optional.empty(), main.getDepthTextureView(), java.util.OptionalDouble.empty());
		RenderSystem.bindDefaultUniforms(newPass);
		pass.set(newPass);
		original.call(instance, chunkSectionsToRender, preparedFrame, newPass);
	}

	@Inject(method = "render", at = @At(value = "RETURN"))
	private void pryzma$endLevelRender(GraphicsResourceAllocator allocator, boolean tick,
									CameraRenderState cameraRenderState, GpuBufferSlice bufferSlice,
									Vector4f clearColor, boolean bl, boolean bl2, CallbackInfo ci) {
		if (pipeline != null) {
			Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
			HandRenderer.INSTANCE.renderTranslucent(cameraRenderState.viewRotationMatrix, cameraRenderState.cameraEntityPartialTicks, camera, cameraRenderState, Minecraft.getInstance().gameRenderer, pipeline);
			net.minecraft.util.profiling.Profiler.get().popPush("pryzma_final");
			pipeline.finalizeLevelRendering();
			pipeline = null;
		}
		this.currentCameraRenderState = null;
		ImmediateState.isRenderingLevel = false;

		ShaderRenderSystem.restoreCullingState();

		if (PryzmaShaders.shouldActivateWireframe() && Minecraft.getInstance().isLocalServer()) {
			ShaderRenderSystem.setPolygonMode(GL43C.GL_FILL);
		}
	}
}
