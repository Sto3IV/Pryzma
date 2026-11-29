package net.pryzma.shader.pipeline.programs;

import net.pryzma.shader.pipeline.ShadedWorldRenderingPipeline;
import net.pryzma.shader.pipeline.WorldRenderingPhase;
import net.pryzma.shader.pipeline.WorldRenderingPipeline;
import net.pryzma.shader.shadows.ShadowRenderer;

public class ShaderOverrides {
	public static ShaderKey getSkyShader(ShadedWorldRenderingPipeline pipeline) {
		if (isSky(pipeline)) {
			return ShaderKey.SKY_BASIC;
		} else {
			return ShaderKey.BASIC;
		}
	}

	public static ShaderKey getSkyTexShader(ShadedWorldRenderingPipeline pipeline) {
		if (isSky(pipeline)) {
			return ShaderKey.SKY_TEXTURED;
		} else {
			return ShaderKey.TEXTURED;
		}
	}

	public static ShaderKey getSkyTexColorShader(ShadedWorldRenderingPipeline pipeline) {
		if (isSky(pipeline)) {
			return ShaderKey.SKY_TEXTURED_COLOR;
		} else {
			return ShaderKey.TEXTURED_COLOR;
		}
	}

	public static ShaderKey getSkyColorShader(ShadedWorldRenderingPipeline pipeline) {
		if (isSky(pipeline)) {
			return ShaderKey.SKY_BASIC_COLOR;
		} else {
			return ShaderKey.BASIC_COLOR;
		}
	}

	public static boolean isBlockEntities(ShadedWorldRenderingPipeline pipeline) {
		return pipeline != null && pipeline.getPhase() == WorldRenderingPhase.BLOCK_ENTITIES;
	}

	public static boolean isEntities(ShadedWorldRenderingPipeline pipeline) {
		return pipeline != null && pipeline.getPhase() == WorldRenderingPhase.ENTITIES;
	}

	public static boolean isSky(ShadedWorldRenderingPipeline pipeline) {
		if (pipeline != null) {
			return switch (pipeline.getPhase()) {
				case CUSTOM_SKY, SKY, SUNSET, SUN, STARS, VOID, MOON -> true;
				default -> false;
			};
		} else {
			return false;
		}
	}

	// ignored: getRendertypeEndGatewayShader (we replace the end portal rendering for shaders)
	// ignored: getRendertypeEndPortalShader (we replace the end portal rendering for shaders)

	public static boolean isPhase(ShadedWorldRenderingPipeline pipeline, WorldRenderingPhase phase) {
		if (pipeline != null) {
			return pipeline.getPhase() == phase;
		} else {
			return false;
		}
	}
}
