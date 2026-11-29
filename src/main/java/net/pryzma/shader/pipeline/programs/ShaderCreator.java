package net.pryzma.shader.pipeline.programs;

import com.google.common.collect.ImmutableSet;
import com.google.common.primitives.Ints;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gl.GLDebug;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.gl.blending.AlphaTest;
import net.pryzma.shader.gl.blending.BlendModeOverride;
import net.pryzma.shader.gl.blending.BufferBlendOverride;
import net.pryzma.shader.gl.framebuffer.GlFramebuffer;
import net.pryzma.shader.gl.shader.ShaderCompileException;
import net.pryzma.shader.gl.shader.ShaderType;
import net.pryzma.shader.gl.state.FogMode;
import net.pryzma.shader.gl.state.ShaderAttributeInputs;
import net.pryzma.shader.pipeline.ShadedWorldRenderingPipeline;
import net.pryzma.shader.pipeline.WorldRenderingPipeline;
import net.pryzma.shader.pipeline.fallback.ShaderSynthesizer;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.pipeline.transform.PatchShaderType;
import net.pryzma.shader.pipeline.transform.ShaderPrinter;
import net.pryzma.shader.pipeline.transform.TransformPatcher;
import net.pryzma.shader.shaderpack.loading.ProgramId;
import net.pryzma.shader.shaderpack.programs.ProgramSource;
import net.pryzma.shader.shaderpack.texture.TextureStage;
import net.pryzma.shader.shadows.ShadowRenderTargets;
import net.pryzma.shader.uniforms.CommonUniforms;
import net.pryzma.shader.uniforms.FrameUpdateNotifier;
import net.pryzma.shader.uniforms.VanillaUniforms;
import net.pryzma.shader.uniforms.builtin.BuiltinReplacementUniforms;
import net.pryzma.shader.uniforms.custom.CustomUniforms;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.KHRDebug;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ShaderCreator {
	public static ShaderSupplier create(WorldRenderingPipeline pipeline, String name, ShaderKey shaderKey, ProgramSource source, ProgramId programId, GlFramebuffer writingToBeforeTranslucent,
										GlFramebuffer writingToAfterTranslucent, AlphaTest fallbackAlpha,
										VertexFormat vertexFormat, ShaderAttributeInputs inputs, FrameUpdateNotifier updateNotifier,
										ShadedWorldRenderingPipeline parent, Supplier<ImmutableSet<Integer>> flipped, FogMode fogMode, boolean isIntensity,
										boolean isFullbright, boolean isShadowPass, boolean isLines, CustomUniforms customUniforms, Patch patch) throws IOException {
		AlphaTest alpha = source.getDirectives().getAlphaTestOverride().orElse(fallbackAlpha);
		BlendModeOverride blendModeOverride = source.getDirectives().getBlendModeOverride().orElse(programId.getBlendModeOverride());

		Map<PatchShaderType, String> transformed = TransformPatcher.patchVanilla(
			name,
			source.getVertexSource().orElseThrow(RuntimeException::new),
			source.getGeometrySource().orElse(null),
			source.getTessControlSource().orElse(null),
			source.getTessEvalSource().orElse(null),
			source.getFragmentSource().orElseThrow(RuntimeException::new),
			alpha, isLines, shaderKey == ShaderKey.CLOUDS, true, shaderKey.getTerrainMode(), inputs, pipeline.getTextureMap(), pipeline.getTextureOverrides(TextureStage.GBUFFERS_AND_SHADOW));
		String vertex = transformed.get(PatchShaderType.VERTEX);
		String geometry = transformed.get(PatchShaderType.GEOMETRY);
		String tessControl = transformed.get(PatchShaderType.TESS_CONTROL);
		String tessEval = transformed.get(PatchShaderType.TESS_EVAL);
		String fragment = transformed.get(PatchShaderType.FRAGMENT);

		ShaderPrinter.printProgram(name).addSources(transformed).print();

		List<BufferBlendOverride> overrides = new ArrayList<>();
		source.getDirectives().getBufferBlendOverrides().forEach(information -> {
			int index = Ints.indexOf(source.getDirectives().getDrawBuffers(), information.index());
			if (index > -1) {
				overrides.add(new BufferBlendOverride(index, information.blendMode()));
			}
		});

		PartialShader id = link(name, vertex, geometry, tessControl, tessEval, fragment, vertexFormat, false);

		VertexFormat finalVertexFormat = vertexFormat;
		return new ShaderSupplier(shaderKey, id, () -> {
			try {
				return new ExtendedShader(id.getFinally(), name, finalVertexFormat, tessControl != null || tessEval != null, writingToBeforeTranslucent, writingToAfterTranslucent, blendModeOverride, alpha, uniforms -> {
					CommonUniforms.addDynamicUniforms(uniforms, FogMode.PER_VERTEX);
					customUniforms.assignTo(uniforms);
					BuiltinReplacementUniforms.addBuiltinReplacementUniforms(uniforms);
					VanillaUniforms.addVanillaUniforms(uniforms);
				}, (samplerHolder, imageHolder) -> {
					parent.addGbufferOrShadowSamplers(samplerHolder, imageHolder, flipped, isShadowPass, inputs.hasTex(), inputs.hasLight(), inputs.hasOverlay());
				}, shaderKey, parent, overrides, customUniforms, patch);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
	}

	public static PartialShader link(String name, String vertex, String geometry, String tessControl, String tessEval, String fragment, VertexFormat vertexFormat, boolean isFallback) throws ShaderCompileException {
		int i = GlStateManager.glCreateProgram();
		if (i <= 0) {
			throw new RuntimeException("Could not create shader program (returned program ID " + i + ")");
		} else {
			int vertexS = createShader(name, ShaderType.VERTEX, vertex);
			int geometryS = createShader(name, ShaderType.GEOMETRY, geometry);
			int tessContS = createShader(name, ShaderType.TESSELATION_CONTROL, tessControl);
			int tessEvalS = createShader(name, ShaderType.TESSELATION_EVAL, tessEval);
			int fragS = createShader(name, ShaderType.FRAGMENT, fragment);

			attachIfValid(i, vertexS);
			attachIfValid(i, geometryS);
			attachIfValid(i, tessContS);
			attachIfValid(i, tessEvalS);
			attachIfValid(i, fragS);

			((VertexFormatExtension) vertexFormat).bindAttributesPryzma(isFallback, i);

			GlStateManager.glLinkProgram(i);

			return new PartialShader(i, vertexS, fragS, geometryS, tessContS, tessEvalS);
		}
	}

	private static void attachIfValid(int i, int s) {
		if (s >= 0) {
			GlStateManager.glAttachShader(i, s);
		}
	}

	private static int createShader(String name, ShaderType shaderType, String source) {
		if (source == null) return -1;

		int shader = GlStateManager.glCreateShader(shaderType.id);
		GlStateManager.glShaderSource(shader, source);
		GlStateManager.glCompileShader(shader);
		String log = ShaderRenderSystem.getShaderInfoLog(shader);

		if (!log.isEmpty()) {
			PryzmaShaders.logger.warn("Shader compilation log for " + name + ": " + log);
		}

		int result = GlStateManager.glGetShaderi(shader, GL20C.GL_COMPILE_STATUS);

		if (result != GL20C.GL_TRUE) {
			throw new ShaderCompileException(name, log);
		}

		return shader;
	}

	public static ShaderSupplier createFallback(String name, ShaderKey shaderKey, GlFramebuffer writingToBeforeTranslucent,
												GlFramebuffer writingToAfterTranslucent, AlphaTest alpha,
												VertexFormat vertexFormat, BlendModeOverride blendModeOverride,
												ShadedWorldRenderingPipeline parent, FogMode fogMode, boolean entityLighting,
												boolean isGlint, boolean isText, boolean intensityTex, boolean isFullbright) throws IOException {
		ShaderAttributeInputs inputs = new ShaderAttributeInputs(vertexFormat, isFullbright, false, isGlint, isText, false);

		boolean isLeash = vertexFormat == DefaultVertexFormat.POSITION_COLOR_LIGHTMAP;
		String vertex = ShaderSynthesizer.vsh(true, shaderKey.getTerrainMode(), inputs, fogMode, entityLighting, isLeash);
		String fragment = ShaderSynthesizer.fsh(inputs, fogMode, alpha, intensityTex, isLeash);

		ShaderPrinter.printProgram(name)
			.addSource(PatchShaderType.VERTEX, vertex)
			.addSource(PatchShaderType.FRAGMENT, fragment)
			.print();

		PartialShader id = link(name, vertex, null, null, null, fragment, vertexFormat, true);

		VertexFormat finalVertexFormat = vertexFormat;
		return new ShaderSupplier(shaderKey, id, () -> {
			try {
				GLDebug.nameObject(KHRDebug.GL_PROGRAM, id.program(), name + "_fallback");

				return new FallbackShader(id.getFinally(), RenderPipelines.ENTITY_CUTOUT, name, finalVertexFormat, writingToBeforeTranslucent,
					writingToAfterTranslucent, blendModeOverride, alpha.reference(), parent);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
	}

	public static ShaderSupplier createFallbackShadow(String name, ShaderKey shaderKey, Supplier<ShadowRenderTargets> shadowSupplier, AlphaTest alpha,
													  VertexFormat vertexFormat, BlendModeOverride blendModeOverride,
													  ShadedWorldRenderingPipeline parent, FogMode fogMode, boolean entityLighting,
													  boolean isGlint, boolean isText, boolean intensityTex, boolean isFullbright) throws IOException {
		ShaderAttributeInputs inputs = new ShaderAttributeInputs(vertexFormat, isFullbright, false, isGlint, isText, false);

		boolean isLeash = vertexFormat == DefaultVertexFormat.POSITION_COLOR_LIGHTMAP;
		String vertex = ShaderSynthesizer.vsh(true, shaderKey.getTerrainMode(), inputs, fogMode, entityLighting, isLeash);
		String fragment = ShaderSynthesizer.fsh(inputs, fogMode, alpha, intensityTex, isLeash);

		ShaderPrinter.printProgram(name)
			.addSource(PatchShaderType.VERTEX, vertex)
			.addSource(PatchShaderType.FRAGMENT, fragment)
			.print();

		PartialShader id = link(name, vertex, null, null, null, fragment, vertexFormat, true);

		VertexFormat finalVertexFormat = vertexFormat;
		return new ShaderSupplier(shaderKey, id, () -> {
			try {
				GlFramebuffer framebuffer = shadowSupplier.get().createShadowFramebuffer(ImmutableSet.of(), new int[]{0});
				return new FallbackShader(id.getFinally(), RenderPipelines.ENTITY_CUTOUT, name, finalVertexFormat, framebuffer, framebuffer, blendModeOverride, alpha.reference(), parent);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
	}

	public static ShaderSupplier createShadow(WorldRenderingPipeline pipeline, String name, ShaderKey shaderKey, ProgramSource source, ProgramId programId, Supplier<ShadowRenderTargets> shadowSupplier, AlphaTest fallbackAlpha,
											  VertexFormat vertexFormat, ShaderAttributeInputs inputs, FrameUpdateNotifier updateNotifier,
											  ShadedWorldRenderingPipeline parent, Supplier<ImmutableSet<Integer>> flipped, FogMode fogMode, boolean isIntensity,
											  boolean isFullbright, boolean isShadowPass, boolean isLines, CustomUniforms customUniforms, Patch patchType) throws IOException {
		AlphaTest alpha = source.getDirectives().getAlphaTestOverride().orElse(fallbackAlpha);
		BlendModeOverride blendModeOverride = source.getDirectives().getBlendModeOverride().orElse(programId.getBlendModeOverride());

		Map<PatchShaderType, String> transformed = TransformPatcher.patchVanilla(
			name,
			source.getVertexSource().orElseThrow(RuntimeException::new),
			source.getGeometrySource().orElse(null),
			source.getTessControlSource().orElse(null),
			source.getTessEvalSource().orElse(null),
			source.getFragmentSource().orElseThrow(RuntimeException::new),
			alpha, isLines, shaderKey == ShaderKey.CLOUDS, true, shaderKey.getTerrainMode(), inputs, pipeline.getTextureMap(), pipeline.getTextureOverrides(TextureStage.GBUFFERS_AND_SHADOW));
		String vertex = transformed.get(PatchShaderType.VERTEX);
		String geometry = transformed.get(PatchShaderType.GEOMETRY);
		String tessControl = transformed.get(PatchShaderType.TESS_CONTROL);
		String tessEval = transformed.get(PatchShaderType.TESS_EVAL);
		String fragment = transformed.get(PatchShaderType.FRAGMENT);

		ShaderPrinter.printProgram(name).addSources(transformed).print();

		List<BufferBlendOverride> overrides = new ArrayList<>();
		source.getDirectives().getBufferBlendOverrides().forEach(information -> {
			int index = Ints.indexOf(source.getDirectives().getDrawBuffers(), information.index());
			if (index > -1) {
				overrides.add(new BufferBlendOverride(index, information.blendMode()));
			}
		});

		PartialShader id = link(name, vertex, geometry, tessControl, tessEval, fragment, vertexFormat, false);

		VertexFormat finalVertexFormat = vertexFormat;
		return new ShaderSupplier(shaderKey, id, () -> {
			GlFramebuffer framebuffer = shadowSupplier.get().createShadowFramebuffer(ImmutableSet.of(), source.getDirectives().hasUnknownDrawBuffers() ? new int[]{0, 1} : source.getDirectives().getDrawBuffers());
			try {
				return new ExtendedShader(id.getFinally(), name, finalVertexFormat, tessControl != null || tessEval != null, framebuffer, framebuffer, blendModeOverride, alpha, uniforms -> {
					CommonUniforms.addDynamicUniforms(uniforms, FogMode.PER_VERTEX);
					customUniforms.assignTo(uniforms);
					BuiltinReplacementUniforms.addBuiltinReplacementUniforms(uniforms);
					VanillaUniforms.addVanillaUniforms(uniforms);
				}, (samplerHolder, imageHolder) -> {
					parent.addGbufferOrShadowSamplers(samplerHolder, imageHolder, flipped, isShadowPass, inputs.hasTex(), inputs.hasLight(), inputs.hasOverlay());
				}, shaderKey, parent, overrides, customUniforms, patchType);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
	}
}
