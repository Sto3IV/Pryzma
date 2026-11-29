package net.pryzma.shader.pipeline.transform.transformer;

import io.github.douira.glsl_transformer.ast.node.TranslationUnit;
import io.github.douira.glsl_transformer.ast.node.type.qualifier.StorageQualifier.StorageType;
import io.github.douira.glsl_transformer.ast.query.Root;
import io.github.douira.glsl_transformer.ast.transform.ASTInjectionPoint;
import io.github.douira.glsl_transformer.ast.transform.ASTParser;
import io.github.douira.glsl_transformer.util.Type;
import net.pryzma.shader.pipeline.transform.PatchShaderType;
import net.pryzma.shader.pipeline.transform.parameter.VanillaParameters;
import net.pryzma.shader.pipeline.transform.parameter.VanillaParameters.TerrainMode;

import static net.pryzma.shader.pipeline.transform.transformer.CommonTransformer.addIfNotExists;

public class VanillaCoreTransformer {
	public static void transform(
		ASTParser t,
		TranslationUnit tree,
		Root root,
		VanillaParameters parameters) {
		boolean hasDynamicTransforms = parameters.terrainMode == TerrainMode.NONE;

		if (parameters.inputs.hasOverlay()) {
			if (!parameters.inputs.isText()) {
				EntityPatcher.patchOverlayColor(t, tree, root, parameters);
			}
			EntityPatcher.patchEntityId(t, tree, root, parameters);
		}

		tree.parseAndInjectNodes(t, ASTInjectionPoint.BEFORE_DECLARATIONS,
			"const float mc_chunkFade = -1.0;",
			"""
				layout(std140) uniform iris_Fog {
				    vec4 FogColor;
				    float FogEnvironmentalStart;
				    float FogEnvironmentalEnd;
				    float FogRenderDistanceStart;
				    float FogRenderDistanceEnd;
				    float FogSkyEnd;
				    float FogCloudsEnd;
				} iris_fogP;
				""",
			"struct iris_FogParameters {" +
				"vec4 color;" +
				"float density;" +
				"float start;" +
				"float end;" +
				"float scale;" +
				"};",
			"iris_FogParameters irisInt_Fog = iris_FogParameters(iris_fogP.FogColor, 0.0, iris_fogP.FogEnvironmentalStart, iris_fogP.FogEnvironmentalEnd, 1.0 / (iris_fogP.FogEnvironmentalEnd - iris_fogP.FogEnvironmentalStart));");

		String transformsBlock = hasDynamicTransforms ? """
			layout(std140) uniform iris_DynamicTransforms {
			    mat4 ModelViewMat;
			    mat4 TextureMat;
			    vec4 ColorModulator;
			    vec3 ModelOffset;
			} iris_transforms;
			""" : """
			layout(std140) uniform iris_TerrainUniform {
			    mat4 ModelViewMat;
			    ivec2 TextureSize;
			} iris_transforms;
			""";

		tree.parseAndInjectNodes(t, ASTInjectionPoint.BEFORE_DECLARATIONS, transformsBlock,
			"""
				layout(std140) uniform iris_Projection {
				    mat4 iris_ProjMat;
				};
				""",
			"""
				layout(std140) uniform iris_Globals {
    ivec3 CameraBlockPos;
    float GlintAlpha;
    vec3 CameraOffset;
    float GameTime;
    vec2 ScreenSize;
    int MenuBlurRadius;
    int UseRgss;
				} iris_globalInfo;
				""");
		if (parameters.terrainMode == TerrainMode.SEPARATE) {
			tree.parseAndInjectNode(t, ASTInjectionPoint.BEFORE_DECLARATIONS, """
				layout(std140) uniform iris_ChunkSection {
				    ivec3 ChunkPosition;
				    float ChunkVisibility;
				} iris_chunkSection;
				""");
		}

		CommonTransformer.transform(t, tree, root, parameters, true);
		CommonTransformer.replaceMidBlock(t, tree, root, parameters);
		root.rename("alphaTestRef", "iris_currentAlphaTest");
		root.replaceReferenceExpressions(t, "modelViewMatrix", "iris_transforms.ModelViewMat");
		root.replaceReferenceExpressions(t, "gl_ModelViewMatrix", "iris_transforms.ModelViewMat");
		root.rename("modelViewMatrixInverse", "iris_ModelViewMatInverse");
		root.rename("gl_ModelViewMatrixInverse", "iris_ModelViewMatInverse");
		CommonTransformer.injectForwardZProjection(t, tree);
		root.replaceReferenceExpressions(t, "projectionMatrix", "pryzma_undoRevZ(iris_ProjMat)");
		root.replaceReferenceExpressions(t, "gl_ProjectionMatrix", "pryzma_undoRevZ(iris_ProjMat)");
		root.rename("projectionMatrixInverse", "iris_ProjMatInverse");
		root.rename("gl_ProjectionMatrixInverse", "iris_ProjMatInverse");

		String textureMatrix = (!hasDynamicTransforms || (parameters.inputs.isGlint() && parameters.inputs.hasOverlay())) ? "mat4(1.0)" : "iris_transforms.TextureMat";
		root.replaceReferenceExpressions(t, "textureMatrix", textureMatrix);
		root.replaceExpressionMatches(t, CommonTransformer.glTextureMatrix0, textureMatrix);

		root.replaceExpressionMatches(t, CommonTransformer.glTextureMatrix1,
			"mat4(vec4(0.00390625, 0.0, 0.0, 0.0), vec4(0.0, 0.00390625, 0.0, 0.0), vec4(0.0, 0.0, 0.00390625, 0.0), vec4(0.03125, 0.03125, 0.03125, 1.0))");
		root.replaceExpressionMatches(t, CommonTransformer.glTextureMatrix2,
			"mat4(vec4(0.00390625, 0.0, 0.0, 0.0), vec4(0.0, 0.00390625, 0.0, 0.0), vec4(0.0, 0.0, 0.00390625, 0.0), vec4(0.03125, 0.03125, 0.03125, 1.0))");
		root.rename("normalMatrix", "iris_NormalMat");
		root.rename("gl_NormalMatrix", "iris_NormalMat");
		addIfNotExists(root, t, tree, "iris_NormalMat", Type.F32MAT3X3, StorageType.UNIFORM);

		String colorModulator = hasDynamicTransforms ? "iris_transforms.ColorModulator" : "vec4(1.0)";
		if (parameters.type == PatchShaderType.VERTEX) {
			if (parameters.terrainMode == TerrainMode.MULTIDRAW) {
				tree.parseAndInjectNode(t, ASTInjectionPoint.BEFORE_DECLARATIONS, "in ivec3 ChunkPosition;");
			}
			String chunkOffsetExpr = switch (parameters.terrainMode) {
				case NONE -> "iris_transforms.ModelOffset";
				case SEPARATE -> "(vec3(iris_chunkSection.ChunkPosition - iris_globalInfo.CameraBlockPos) + iris_globalInfo.CameraOffset)";
				case MULTIDRAW -> "(vec3(ChunkPosition - iris_globalInfo.CameraBlockPos) + iris_globalInfo.CameraOffset)";
			};
			root.replaceReferenceExpressions(t, "chunkOffset", chunkOffsetExpr);
		} else {
			root.replaceReferenceExpressions(t, "chunkOffset", hasDynamicTransforms ? "iris_transforms.ModelOffset" : "vec3(0.0)");
		}

		CommonTransformer.upgradeStorageQualifiers(t, tree, root, parameters);

		if (parameters.type == PatchShaderType.VERTEX) {
			CommonTransformer.patchIntegerAttribute(t, tree, root, "mc_Entity", "iris_Entity", parameters.inputs.getEntityComponents());

			root.replaceReferenceExpressions(t, "gl_Vertex", "vec4(iris_Position, 1.0)");
			root.rename("vaPosition", "iris_Position");
			if (parameters.inputs.hasColor()) {
				root.replaceReferenceExpressions(t, "vaColor", "iris_Color * " + colorModulator);
				root.replaceReferenceExpressions(t, "gl_Color", "iris_Color * " + colorModulator);
			} else {
				root.replaceReferenceExpressions(t, "vaColor", colorModulator);
				root.replaceReferenceExpressions(t, "gl_Color", colorModulator);
			}
			root.rename("vaNormal", "iris_Normal");
			root.rename("gl_Normal", "iris_Normal");
			root.rename("vaUV0", "iris_UV0");
			root.replaceReferenceExpressions(t, "gl_MultiTexCoord0", "vec4(iris_UV0, 0.0, 1.0)");
			if (parameters.inputs.hasLight()) {
				root.replaceReferenceExpressions(t, "gl_MultiTexCoord1", "vec4(iris_UV2, 0.0, 1.0)");
				root.replaceReferenceExpressions(t, "gl_MultiTexCoord2", "vec4(iris_UV2, 0.0, 1.0)");
				root.rename("vaUV2", "iris_UV2");
			} else {
				root.replaceReferenceExpressions(t, "gl_MultiTexCoord1", "vec4(240.0, 240.0, 0.0, 1.0)");
				root.replaceReferenceExpressions(t, "gl_MultiTexCoord2", "vec4(240.0, 240.0, 0.0, 1.0)");
				root.rename("vaUV2", "iris_UV2");
			}
			root.rename("vaUV1", "iris_UV1");

			addIfNotExists(root, t, tree, "iris_Color", Type.F32VEC4, StorageType.IN);
			addIfNotExists(root, t, tree, "iris_Position", Type.F32VEC3, StorageType.IN);
			addIfNotExists(root, t, tree, "iris_Normal", Type.F32VEC3, StorageType.IN);
			addIfNotExists(root, t, tree, "iris_UV0", Type.F32VEC2, StorageType.IN);
			addIfNotExists(root, t, tree, "iris_UV1", Type.F32VEC2, StorageType.IN);
			addIfNotExists(root, t, tree, "iris_UV2", Type.F32VEC2, StorageType.IN);
		}

	}
}
