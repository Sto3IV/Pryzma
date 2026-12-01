package net.pryzma.shader.samplers;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.pryzma.shader.gl.image.GlImage;
import net.pryzma.shader.gl.sampler.GlSampler;
import net.pryzma.shader.gl.sampler.SamplerHolder;
import net.pryzma.shader.gl.state.StateUpdateNotifiers;
import net.pryzma.shader.gl.texture.TextureAccess;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.pipeline.ShadedWorldRenderingPipeline;
import net.pryzma.shader.pipeline.WorldRenderingPipeline;
import net.pryzma.shader.shaderpack.properties.PackRenderTargetDirectives;
import net.pryzma.shader.shaderpack.properties.PackShadowDirectives;
import net.pryzma.shader.shadows.ShadowRenderTargets;
import net.pryzma.shader.targets.RenderTarget;
import net.pryzma.shader.targets.RenderTargets;
import net.minecraft.client.renderer.texture.AbstractTexture;

import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class ShaderSamplers {
	public static final int ALBEDO_TEXTURE_UNIT = 0;
	public static final int OVERLAY_TEXTURE_UNIT = 1;
	public static final int LIGHTMAP_TEXTURE_UNIT = 2;

	public static final ImmutableSet<Integer> WORLD_RESERVED_TEXTURE_UNITS = ImmutableSet.of(0, 1, 2, net.pryzma.shader.pipeline.programs.PrBindings.AUX_TEXTURE);
	public static final ImmutableSet<Integer> SODIUM_RESERVED_TEXTURE_UNITS = ImmutableSet.of(0, 2);

	// TODO: In composite programs, there shouldn't be any reserved textures.
	// We need a way to restore these texture bindings.
	public static final ImmutableSet<Integer> COMPOSITE_RESERVED_TEXTURE_UNITS = ImmutableSet.of(1, 2);
	private static GlSampler SHADOW_SAMPLER_NEAREST;
	private static GlSampler SHADOW_SAMPLER_LINEAR;

	private ShaderSamplers() {
		// no construction allowed
	}

	public static void initRenderer() {
		SHADOW_SAMPLER_NEAREST = new GlSampler(false, false, true, true);
		SHADOW_SAMPLER_LINEAR = new GlSampler(true, false, true, true);
		GlSampler LINEAR_MIPMAP = new GlSampler(true, true, false, false);
		GlSampler NEAREST_MIPMAP = new GlSampler(false, true, false, false);
	}

	public static void addRenderTargetSamplers(SamplerHolder samplers, Supplier<ImmutableSet<Integer>> flipped,
											   RenderTargets renderTargets, boolean isFullscreenPass, WorldRenderingPipeline pipeline) {
		// colortex0,1,2,3 are only able to be sampled from fullscreen passes.
		// PryzmaShaders could lift this restriction, though I'm not sure if it could cause issues.
		int startIndex = isFullscreenPass ? 0 : 4;

		for (int i = startIndex; i < renderTargets.getRenderTargetCount(); i++) {
			final int index = i;

			IntSupplier texture = () -> {
				ImmutableSet<Integer> flippedBuffers = flipped.get();
				RenderTarget target = renderTargets.getOrCreate(index);

				if (flippedBuffers.contains(index)) {
					return target.getAltTexture();
				} else {
					return target.getMainTexture();
				}
			};

			final String name = "colortex" + i;

			// TODO: How do custom textures interact with aliases?

			if (i < PackRenderTargetDirectives.LEGACY_RENDER_TARGETS.size()) {
				String legacyName = PackRenderTargetDirectives.LEGACY_RENDER_TARGETS.get(i);

				if (samplers.hasSampler(legacyName) || samplers.hasSampler(name)) {
					renderTargets.createIfUnsure(index);
				}

				// colortex0 is the default sampler in fullscreen passes
				if (i == 0 && isFullscreenPass) {
					samplers.addDefaultSampler(TextureType.TEXTURE_2D, texture, null, null, name, legacyName);
				} else {
					samplers.addDynamicSampler(TextureType.TEXTURE_2D, texture, null, name, legacyName);
				}
			} else {
				if (samplers.hasSampler(name)) {
					renderTargets.createIfUnsure(index);
				}

				samplers.addDynamicSampler(texture, name);
			}
		}

		// Distant Horizons depths: the Farlands LOD's while its option is on (the pack then sees DISTANT_HORIZONS),
		// no texture otherwise. Programs are rebuilt when the option changes, so the choice is made once here.
		if (net.pryzma.farlands.client.iris.IrisState.active() && pipeline instanceof ShadedWorldRenderingPipeline shaded) {
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, () -> shaded.farlandsDepthTexture(false), null, "dhDepthTex", "dhDepthTex0");
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, () -> shaded.farlandsDepthTexture(true), null, "dhDepthTex1");
		} else {
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, () -> 0, null, "dhDepthTex", "dhDepthTex0");
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, () -> 0, null, "dhDepthTex1");
		}
	}

	public static void addNoiseSampler(SamplerHolder samplers, TextureAccess sampler) {
		samplers.addDynamicSampler(sampler.getTextureId(), "noisetex");
	}

	public static boolean hasShadowSamplers(SamplerHolder samplers) {
		// TODO: Keep this up to date with the actual definitions.
		// TODO: Don't query image presence using the sampler interface even though the current underlying implementation
		//       is the same.
		ImmutableList.Builder<String> shadowSamplers = ImmutableList.<String>builder().add("shadowtex0", "shadowtex0DH", "shadowtex0HW", "shadowtex1", "shadowtex1HW", "shadowtex1DH", "shadow", "watershadow",
			"shadowcolor");

		for (int i = 0; i < PackShadowDirectives.MAX_SHADOW_COLOR_BUFFERS_IRIS; i++) {
			shadowSamplers.add("shadowcolor" + i);
			shadowSamplers.add("shadowcolorimg" + i);
		}

		for (String samplerName : shadowSamplers.build()) {
			if (samplers.hasSampler(samplerName)) {
				return true;
			}
		}

		return false;
	}

	public static boolean addShadowSamplers(SamplerHolder samplers, ShadowRenderTargets shadowRenderTargets, ImmutableSet<Integer> flipped, boolean separateHardwareSamplers) {
		boolean usesShadows;

		// TODO: figure this out from parsing the shader source code to be 100% compatible with the legacy
		// shader packs that rely on this behavior.
		boolean waterShadowEnabled = samplers.hasSampler("watershadow");

		if (waterShadowEnabled) {
			usesShadows = true;
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTexture()::getTextureId, separateHardwareSamplers ? null : shadowRenderTargets.getSamplerFor(0), "shadowtex0", "watershadow");
			if (samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTextureNoTranslucents()::getTextureId, separateHardwareSamplers ? null : shadowRenderTargets.getSamplerFor(1),
				"shadowtex1", "shadow")) {
				shadowRenderTargets.markTranslucentDepthUsed();
			}
		} else {
			usesShadows = samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTexture()::getTextureId, separateHardwareSamplers ? null : shadowRenderTargets.getSamplerFor(0), "shadowtex0", "shadow");
			if (samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTextureNoTranslucents()::getTextureId, separateHardwareSamplers ? null : shadowRenderTargets.getSamplerFor(1), "shadowtex1")) {
				usesShadows = true;
				shadowRenderTargets.markTranslucentDepthUsed();
			}
		}

		if (flipped == null) {
			if (samplers.addDynamicSampler(() -> shadowRenderTargets.getColorTextureId(0), "shadowcolor")) {
				shadowRenderTargets.createIfEmpty(0);
			}
			for (int i = 0; i < shadowRenderTargets.getRenderTargetCount(); i++) {
				int finalI = i;
				if (samplers.addDynamicSampler(() -> shadowRenderTargets.getColorTextureId(finalI), "shadowcolor" + i)) {
					shadowRenderTargets.createIfEmpty(finalI);
				}
			}
		} else {
			if (samplers.addDynamicSampler(() -> flipped.contains(0) ? shadowRenderTargets.get(0).getAltTexture() : shadowRenderTargets.get(0).getMainTexture(), "shadowcolor")) {
				shadowRenderTargets.createIfEmpty(0);
			}

			for (int i = 0; i < shadowRenderTargets.getRenderTargetCount(); i++) {
				int finalI = i;
				if (samplers.addDynamicSampler(() -> flipped.contains(finalI) ? shadowRenderTargets.get(finalI).getAltTexture() : shadowRenderTargets.get(finalI).getMainTexture(), "shadowcolor" + i)) {
					shadowRenderTargets.createIfEmpty(finalI);
				}
			}
		}

		if (shadowRenderTargets.isHardwareFiltered(0) && separateHardwareSamplers) {
			samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTexture()::getTextureId, shadowRenderTargets.getSamplerFor(0), "shadowtex0HW");
		}

		if (shadowRenderTargets.isHardwareFiltered(1) && separateHardwareSamplers) {
			if (samplers.addDynamicSampler(TextureType.TEXTURE_2D, shadowRenderTargets.getDepthTextureNoTranslucents()::getTextureId, shadowRenderTargets.getSamplerFor(1), "shadowtex1HW")) {
				shadowRenderTargets.markTranslucentDepthUsed();
			}
		}

		return usesShadows;
	}

	public static boolean hasPBRSamplers(SamplerHolder samplers) {
		return samplers.hasSampler("normals") || samplers.hasSampler("specular");
	}

	public static void addLevelSamplers(SamplerHolder samplers, WorldRenderingPipeline pipeline, AbstractTexture whitePixel, boolean hasTexture, boolean hasLightmap, boolean hasOverlay) {
		if (hasTexture) {
			samplers.addExternalSampler(ALBEDO_TEXTURE_UNIT, "tex", "texture", "gtexture");
		} else {
			// TODO: Rebind unbound sampler IDs instead of hardcoding a list...
			samplers.addDynamicSampler(() -> net.pryzma.shader.pbr.TextureTracker.getTextureId(whitePixel), "tex", "texture", "gtexture",
				"gcolor", "colortex0");
		}

		if (hasLightmap) {
			samplers.addExternalSampler(LIGHTMAP_TEXTURE_UNIT, "lightmap");
		} else {
			samplers.addDynamicSampler(() -> net.pryzma.shader.pbr.TextureTracker.getTextureId(whitePixel), "lightmap");
		}

		if (hasOverlay) {
			samplers.addExternalSampler(OVERLAY_TEXTURE_UNIT, "iris_overlay");
		} else {
			samplers.addDynamicSampler(() -> net.pryzma.shader.pbr.TextureTracker.getTextureId(whitePixel), "iris_overlay");
		}

		samplers.addDynamicSampler(pipeline::getCurrentNormalTexture, StateUpdateNotifiers.normalTextureChangeNotifier, "normals");
		samplers.addDynamicSampler(pipeline::getCurrentSpecularTexture, StateUpdateNotifiers.specularTextureChangeNotifier, "specular");
	}

	public static void addWorldDepthSamplers(SamplerHolder samplers, RenderTargets renderTargets) {
		samplers.addDynamicSampler(renderTargets::getDepthTexture, "depthtex0");
		if (samplers.addDynamicSampler(renderTargets.getDepthTextureNoTranslucents()::getTextureId, "depthtex1")) {
			renderTargets.markTranslucentDepthUsed();
		}
		if (samplers.addDynamicSampler(renderTargets.getDepthTextureNoHand()::getTextureId,
			"depthtex2")) {
			renderTargets.markHandDepthUsed();
		}
	}

	public static void addCompositeSamplers(SamplerHolder samplers, RenderTargets renderTargets) {
		samplers.addDynamicSampler(renderTargets::getDepthTexture,
			"gdepthtex", "depthtex0");
		if (samplers.addDynamicSampler(renderTargets.getDepthTextureNoTranslucents()::getTextureId,
			"depthtex1")) {
			renderTargets.markTranslucentDepthUsed();
		}
		if (samplers.addDynamicSampler(renderTargets.getDepthTextureNoHand()::getTextureId,
			"depthtex2")) {
			renderTargets.markHandDepthUsed();
		}
	}

	public static void addCustomTextures(SamplerHolder samplers, Object2ObjectMap<String, TextureAccess> customTextures) {
		customTextures.forEach((name, texture) -> samplers.addDynamicSampler(texture.getType(), texture.getTextureId(), null, name));
	}

	public static void addCustomImages(SamplerHolder images, Set<GlImage> customImages) {
		customImages.forEach(image -> {
			if (image.getSamplerName() != null) {
				images.addDynamicSampler(image.getTarget(), image::getId, null, image.getSamplerName());
			}
		});
	}
}
