package net.pryzma.shader.pipeline.programs;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.pryzma.shader.compat.SkipList;
import net.pryzma.shader.gl.GLDebug;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.gl.blending.AlphaTest;
import net.pryzma.shader.gl.blending.BlendModeOverride;
import net.pryzma.shader.gl.blending.BufferBlendOverride;
import net.pryzma.shader.gl.blending.DepthColorStorage;
import net.pryzma.shader.gl.framebuffer.GlFramebuffer;
import net.pryzma.shader.gl.image.ImageHolder;
import net.pryzma.shader.gl.program.ProgramImages;
import net.pryzma.shader.gl.program.ProgramSamplers;
import net.pryzma.shader.gl.program.ProgramUniforms;
import net.pryzma.shader.gl.sampler.SamplerHolder;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.gl.uniform.DynamicLocationalUniformHolder;
import net.pryzma.shader.helpers.MatrixUtils;
import net.pryzma.shader.mixinterface.GpuTextureInterface;
import net.pryzma.shader.mixinterface.ShaderInstanceInterface;
import net.pryzma.shader.pipeline.ShadedWorldRenderingPipeline;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.samplers.ShaderSamplers;
import net.pryzma.shader.shadows.ShadowRenderer;
import net.pryzma.shader.shadows.ShadowRenderingState;
import net.pryzma.shader.uniforms.CapturedRenderingState;
import net.pryzma.shader.uniforms.custom.CustomUniforms;
import net.pryzma.shader.vertices.ImmediateState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL46C;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class ExtendedShader extends GlProgram implements PrProgram {
	private final boolean intensitySwizzle;
	private final List<BufferBlendOverride> bufferBlendOverrides;
	private final boolean hasOverrides;
	private final int modelViewInverse;
	private final int projectionInverse;
	private final Matrix3f normalMatrix = new Matrix3f();
	private final CustomUniforms customUniforms;
	private final ShadedWorldRenderingPipeline parent;
	private final ProgramUniforms uniforms;
	private final ProgramSamplers samplers;
	private final ProgramImages images;
	private final GlFramebuffer writingToBeforeTranslucent;
	private final GlFramebuffer writingToAfterTranslucent;
	private final BlendModeOverride blendModeOverride;
	private final float alphaTest;
	private final boolean usesTessellation;
	private final Matrix4f tempMatrix4f = new Matrix4f();
	private final Matrix4f cachedMvSource = new Matrix4f();
	private final Matrix4f cachedProjSource = new Matrix4f();
	private boolean hasSentMvInverse;
	private boolean hasSentProjInverse;
	private final float[] tempFloats = new float[16];
	private final float[] tempF = new float[9];
	private final int normalMat;
	private boolean hasUV;
	private boolean isSetup;
	private final ShadedWorldRenderingPipeline pipeline;

	public ExtendedShader(int programId, String string, VertexFormat vertexFormat, boolean usesTessellation,
						  GlFramebuffer writingToBeforeTranslucent, GlFramebuffer writingToAfterTranslucent,
						  BlendModeOverride blendModeOverride, AlphaTest alphaTest,
						  Consumer<DynamicLocationalUniformHolder> uniformCreator, BiConsumer<SamplerHolder, ImageHolder> samplerCreator, ShaderKey shaderKey,
						  ShadedWorldRenderingPipeline parent, @Nullable List<BufferBlendOverride> bufferBlendOverrides, CustomUniforms customUniforms, Patch patch) throws IOException {
		super(programId, string);

		this.pipeline = parent;

		GLDebug.nameObject(GL43C.GL_PROGRAM, programId, string);

		((ShaderInstanceInterface) this).setShouldSkip(SkipList.NONE);

		if (vertexFormat.contains("UV0")) {
			this.hasUV = true;
		}

		super.setupBindGroupLayouts(PrBindings.canonicalUniforms());

		ProgramUniforms.Builder uniformBuilder = ProgramUniforms.builder(string, programId);
		ProgramSamplers.Builder samplerBuilder = ProgramSamplers.builder(programId, ShaderSamplers.WORLD_RESERVED_TEXTURE_UNITS);
		uniformCreator.accept(uniformBuilder);
		this.normalMat = GlStateManager._glGetUniformLocation(programId, "iris_NormalMat");
		ProgramImages.Builder builder = ProgramImages.builder(programId);
		samplerCreator.accept(samplerBuilder, builder);
		samplerBuilder.addDynamicSampler(TextureType.TEXTURE_2D,
			() -> getGlintSamplerFor(shaderKey, pipeline), null, "glintTexture");
		customUniforms.mapholderToPass(uniformBuilder, this);
		this.usesTessellation = usesTessellation;

		uniforms = uniformBuilder.buildUniforms();
		this.customUniforms = customUniforms;
		samplers = samplerBuilder.build();
		images = builder.build();
		this.writingToBeforeTranslucent = writingToBeforeTranslucent;
		this.writingToAfterTranslucent = writingToAfterTranslucent;
		this.blendModeOverride = blendModeOverride;
		this.bufferBlendOverrides = bufferBlendOverrides;
		this.hasOverrides = bufferBlendOverrides != null && !bufferBlendOverrides.isEmpty();
		this.alphaTest = alphaTest.reference();
		this.parent = parent;

		this.modelViewInverse = GlStateManager._glGetUniformLocation(programId, "iris_ModelViewMatInverse");
		this.projectionInverse = GlStateManager._glGetUniformLocation(programId, "iris_ProjMatInverse");

		this.intensitySwizzle = shaderKey.isIntensity();
	}

	private int getGlintSamplerFor(ShaderKey shaderKey, ShadedWorldRenderingPipeline pipeline) {
		if (shaderKey.isGlint() && shaderKey.getVertexFormat().contains("UV1")) {
			if (shaderKey == ShaderKey.ENTITIES_CUTOUT_GLINT_ARMOR || shaderKey == ShaderKey.HAND_CUTOUT_GLINT_ARMOR
				|| shaderKey == ShaderKey.HAND_TRANSLUCENT_GLINT_ARMOR) {
				return ((GpuTextureInterface) Minecraft.getInstance().getTextureManager().getTexture(
					ItemFeatureRenderer.ENCHANTED_GLINT_ARMOR).getTexture()).pryzma$getGlId();
			} else {
				return ((GpuTextureInterface) Minecraft.getInstance().getTextureManager().getTexture(
					ItemFeatureRenderer.ENCHANTED_GLINT_ITEM).getTexture()).pryzma$getGlId();
			}
		}
		return ((GpuTextureInterface) pipeline.getWhitePixel().getTexture()).pryzma$getGlId();
	}

	public boolean isIntensitySwizzle() {
		return intensitySwizzle;
	}

	@Override
	public void pryzma$clearState() {
		ProgramUniforms.clearActiveUniforms();
		ProgramSamplers.clearActiveSamplers();

		if (this.blendModeOverride != null || hasOverrides) {
			BlendModeOverride.restore();
		}

		isSetup = false;
	}

	@Override
	public void pryzma$setupState(List<BindGroupLayout.UniformDescription> samplers) {
		isSetup = true;
		ShaderRenderSystem.flushPendingMemoryBarrier();
		DepthColorStorage.unlockDepthColor();

		CapturedRenderingState.INSTANCE.setCurrentAlphaTest(alphaTest);
		GlStateManager._glUseProgram(getProgramId());

		if (modelViewInverse > -1 || normalMat > -1) {
			pryzma$updateModelViewUniforms();
		}

		if (projectionInverse > -1) {
			pryzma$updateProjectionInverseUniform();
		}

		ImmediateState.usingTessellation = usesTessellation;

		if (!hasUV) {
			ShaderRenderSystem.bindTextureToUnit(GL46C.GL_TEXTURE_2D, 0, ((GpuTextureInterface) pipeline.getWhitePixel().getTexture()).pryzma$getGlId());
		}

		this.samplers.update();
		uniforms.update();

		customUniforms.push(this);

		images.update();
		if (hasActiveImages() || net.pryzma.shader.gl.buffer.ShaderStorageBufferHolder.hasActiveBuffers()) {
			ShaderRenderSystem.markDefaultMemoryBarrierPending();
		}

		BlendModeOverride.restore();

		if (this.blendModeOverride != null) {
			this.blendModeOverride.apply();
		}

		if (hasOverrides) {
			bufferBlendOverrides.forEach(BufferBlendOverride::apply);
		}

		if (parent.isBeforeTranslucent) {
			writingToBeforeTranslucent.bind();
		} else {
			writingToAfterTranslucent.bind();
		}
	}

	private void pryzma$updateModelViewUniforms() {
		Matrix4fc mv = RenderSystem.getModelViewMatrixCopy();
		if (hasSentMvInverse && cachedMvSource.equals(mv)) {
			return;
		}
		cachedMvSource.set(mv);
		hasSentMvInverse = true;
		mv.invert(tempMatrix4f);
		if (modelViewInverse > -1) {
			ShaderRenderSystem.uniformMatrix4fv(modelViewInverse, false, tempMatrix4f.get(tempFloats));
		}
		if (normalMat > -1) {
			ShaderRenderSystem.uniformMatrix3fv(normalMat, false, tempMatrix4f.transpose3x3(normalMatrix).get(tempF));
		}
	}

	private void pryzma$updateProjectionInverseUniform() {
		Matrix4fc proj = ShadowRenderingState.areShadowsCurrentlyBeingRendered()
			? MatrixUtils.undoRevZ(ShadowRenderer.PROJECTION)
			: CapturedRenderingState.INSTANCE.getGbufferProjection();
		if (proj == null || (hasSentProjInverse && cachedProjSource.equals(proj))) {
			return;
		}
		cachedProjSource.set(proj);
		hasSentProjInverse = true;
		ShaderRenderSystem.uniformMatrix4fv(projectionInverse, false, proj.invert(tempMatrix4f).get(tempFloats));
	}

	@Override
	public void pryzma$refreshMatrices() {
		if (modelViewInverse > -1 || normalMat > -1) {
			pryzma$updateModelViewUniforms();
		}
		if (projectionInverse > -1) {
			pryzma$updateProjectionInverseUniform();
		}
	}

	public boolean hasActiveImages() {
		return images.getActiveImages() > 0;
	}

	@Override
	public int pryzma$getBlockIndex(int program, CharSequence uniformBlockName) {
		if (((String) uniformBlockName).contains("u_")) {
			return GL46C.glGetUniformBlockIndex(program, uniformBlockName);
		}
		return GL46C.glGetUniformBlockIndex(program, "iris_" + uniformBlockName);
	}

	public boolean usesTessellation() {
		return usesTessellation;
	}

	@Override
	public boolean pryzma$isSetUp() {
		return isSetup;
	}
}
