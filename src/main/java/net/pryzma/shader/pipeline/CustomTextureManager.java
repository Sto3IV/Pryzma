package net.pryzma.shader.pipeline;

import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.gl.texture.GlTexture;
import net.pryzma.shader.gl.texture.TextureAccess;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.gl.texture.TextureWrapper;
import net.pryzma.shader.pbr.format.TextureFormat;
import net.pryzma.shader.pbr.format.TextureFormatLoader;
import net.pryzma.shader.pbr.texture.PBRAtlasTexture;
import net.pryzma.shader.pbr.texture.PBRTextureHolder;
import net.pryzma.shader.pbr.texture.PBRTextureManager;
import net.pryzma.shader.pbr.texture.PBRType;
import net.pryzma.shader.shaderpack.properties.PackDirectives;
import net.pryzma.shader.shaderpack.texture.CustomTextureData;
import net.pryzma.shader.shaderpack.texture.TextureStage;
import net.pryzma.shader.targets.backed.NativeImageBackedCustomTexture;
import net.pryzma.shader.targets.backed.NativeImageBackedNoiseTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.apache.commons.io.FilenameUtils;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL46C;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public class CustomTextureManager {
	private final EnumMap<TextureStage, Object2ObjectMap<String, TextureAccess>> customTextureIdMap = new EnumMap<>(TextureStage.class);
	private final Object2ObjectMap<String, TextureAccess> extendedCustomTextures = new Object2ObjectOpenHashMap<>();
	private final TextureAccess noise;

	/**
	 * List of all OpenGL texture objects owned by this CustomTextureManager that need to be deleted in order to avoid
	 * leaks.
	 * Make sure any textures added to this list call releaseId from the close method.
	 */
	private final List<AbstractTexture> ownedTextures = new ArrayList<>();
	private final List<GlTexture> ownedRawTextures = new ArrayList<>();

	public CustomTextureManager(PackDirectives packDirectives,
								EnumMap<TextureStage, Object2ObjectMap<String, CustomTextureData>> customTextureDataMap,
								Object2ObjectMap<String, CustomTextureData> extendedCustomTextureDataMap, CustomTextureData customNoiseTextureData) {
		customTextureDataMap.forEach((textureStage, customTextureStageDataMap) -> {
			Object2ObjectMap<String, TextureAccess> customTextureIds = new Object2ObjectOpenHashMap<>();

			customTextureStageDataMap.forEach((samplerName, textureData) -> {
				try {
					customTextureIds.put(samplerName, createCustomTexture(textureData));
				} catch (IOException | net.minecraft.IdentifierException e) {
					PryzmaShaders.logger.error("Unable to parse the image data for the custom texture on stage "
						+ textureStage + ", sampler " + samplerName, e);
				}
			});

			customTextureIdMap.put(textureStage, customTextureIds);
		});

		extendedCustomTextureDataMap.forEach((name, texture) -> {
			try {
				extendedCustomTextures.put(name, createCustomTexture(texture));
			} catch (IOException e) {
				PryzmaShaders.logger.error("Unable to parse the image data for the custom texture on sampler " + name, e);
			}
		});

		if (customNoiseTextureData == null) {
			final int noiseTextureResolution = packDirectives.getNoiseTextureResolution();

			NativeImageBackedNoiseTexture texture = new NativeImageBackedNoiseTexture(noiseTextureResolution);
			ownedTextures.add(texture);

			noise = texture;
		} else {
			try {
				noise = createCustomTexture(customNoiseTextureData);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		}
	}

	private TextureAccess createCustomTexture(CustomTextureData textureData) throws IOException {
		if (textureData instanceof CustomTextureData.PngData) {
			NativeImageBackedCustomTexture texture = new NativeImageBackedCustomTexture((CustomTextureData.PngData) textureData);
			ownedTextures.add(texture);

			return texture;
		} else if (textureData instanceof CustomTextureData.LightmapMarker) {
			// Special code path for the light texture. While shader packs hardcode the primary light texture, it's
			// possible that a mod will create a different light texture, so this code path is robust to that.
			return new TextureWrapper(() -> ((com.mojang.renderpearl.backend.opengl.GlTextureView) Minecraft.getInstance().gameRenderer.lightmap()).glId(), TextureType.TEXTURE_2D);
		} else if (textureData instanceof CustomTextureData.RawData1D rawData1D) {
			GlTexture texture = new GlTexture(TextureType.TEXTURE_1D, rawData1D.getSizeX(), 0, 0, rawData1D.getInternalFormat().getGlFormat(), rawData1D.getPixelFormat().getGlFormat(), rawData1D.getPixelType().getGlFormat(), rawData1D.getContent(), rawData1D.getFilteringData());
			ownedRawTextures.add(texture);

			return texture;
		} else if (textureData instanceof CustomTextureData.RawDataRect rawDataRect) {
			GlTexture texture = new GlTexture(TextureType.TEXTURE_RECTANGLE, rawDataRect.getSizeX(), rawDataRect.getSizeY(), 0, rawDataRect.getInternalFormat().getGlFormat(), rawDataRect.getPixelFormat().getGlFormat(), rawDataRect.getPixelType().getGlFormat(), rawDataRect.getContent(), rawDataRect.getFilteringData());
			ownedRawTextures.add(texture);

			return texture;
		} else if (textureData instanceof CustomTextureData.RawData2D rawData2D) {
			GlTexture texture = new GlTexture(TextureType.TEXTURE_2D, rawData2D.getSizeX(), rawData2D.getSizeY(), 0, rawData2D.getInternalFormat().getGlFormat(), rawData2D.getPixelFormat().getGlFormat(), rawData2D.getPixelType().getGlFormat(), rawData2D.getContent(), rawData2D.getFilteringData());
			ownedRawTextures.add(texture);

			return texture;
		} else if (textureData instanceof CustomTextureData.RawData3D rawData3D) {
			GlTexture texture = new GlTexture(TextureType.TEXTURE_3D, rawData3D.getSizeX(), rawData3D.getSizeY(), rawData3D.getSizeZ(), rawData3D.getInternalFormat().getGlFormat(), rawData3D.getPixelFormat().getGlFormat(), rawData3D.getPixelType().getGlFormat(), rawData3D.getContent(), rawData3D.getFilteringData());
			ownedRawTextures.add(texture);

			return texture;
		} else if (textureData instanceof CustomTextureData.ResourceData resourceData) {
			String namespace = resourceData.getNamespace();
			String location = resourceData.getLocation();

			String withoutExtension;
			int extensionIndex = FilenameUtils.indexOfExtension(location);
			if (extensionIndex != -1) {
				withoutExtension = location.substring(0, extensionIndex);
			} else {
				withoutExtension = location;
			}
			PBRType pbrType = PBRType.fromFileLocation(withoutExtension);

			TextureManager textureManager = Minecraft.getInstance().getTextureManager();

			if (pbrType == null) {
				Identifier textureLocation = Identifier.fromNamespaceAndPath(namespace, location);

				// NB: We have to re-query the TextureManager for the texture object every time. This is because the
				//     AbstractTexture object could be removed / deleted from the TextureManager on resource reloads,
				//     and we could end up holding on to a deleted texture unless we added special code to handle resource
				//     reloads. Re-fetching the texture from the TextureManager every time is the most robust approach for
				//     now.
				return wrapResourceTexture(textureManager, textureLocation);
			} else {
				location = location.substring(0, extensionIndex - pbrType.getSuffix().length()) + location.substring(extensionIndex);
				Identifier textureLocation = Identifier.fromNamespaceAndPath(namespace, location);

				return new TextureWrapper(() -> {
					AbstractTexture texture = textureManager.getTexture(textureLocation);

					if (texture != null) {
						int id = getTextureGlId(texture, textureManager);
						PBRTextureHolder pbrHolder = PBRTextureManager.INSTANCE.getOrLoadHolder(id);
						AbstractTexture pbrTexture = switch (pbrType) {
							case NORMAL -> pbrHolder.normalTexture();
							case SPECULAR -> pbrHolder.specularTexture();
						};

						TextureFormat textureFormat = TextureFormatLoader.getFormat();
						if (textureFormat != null) {
							int pbrId = getTextureGlId(pbrTexture, textureManager);
							int previousBinding = org.lwjgl.opengl.GL11C.glGetInteger(org.lwjgl.opengl.GL11C.GL_TEXTURE_BINDING_2D);
							GlStateManager._bindTexture(pbrId);
							textureFormat.setupTextureParameters(pbrType, pbrTexture);
							GlStateManager._bindTexture(previousBinding);
						}

						return getTextureGlId(pbrTexture, textureManager);
					}

					return getTextureGlId(null, textureManager);
				}, TextureType.TEXTURE_2D);
			}
		}
		throw new IllegalArgumentException("Don't know texture type!");
	}

	private static TextureAccess wrapResourceTexture(TextureManager textureManager, Identifier textureLocation) {
		final int[] syncedId = { -1 };
		final GpuSampler[] syncedSampler = { null };
		return new TextureWrapper(() -> {
			AbstractTexture texture = textureManager.getTexture(textureLocation);
			if (texture != null && texture.getTexture() instanceof com.mojang.renderpearl.backend.opengl.GlTexture gl) {
				int glId = gl.glId();
				GpuSampler sampler = texture.getSampler();
				if (glId != syncedId[0] || sampler != syncedSampler[0]) {
					syncTextureSampler(glId, gl, sampler);
					syncedId[0] = glId;
					syncedSampler[0] = sampler;
				}
				return glId;
			}
			return getTextureGlId(null, textureManager);
		}, TextureType.TEXTURE_2D);
	}

	private static void syncTextureSampler(int textureId, com.mojang.renderpearl.backend.opengl.GlTexture gl, GpuSampler sampler) {
		if (textureId <= 0 || sampler == null) {
			return;
		}
		boolean hasMipmaps = gl.getMipLevels() > 1 && (sampler.getMaxLod().isEmpty() || sampler.getMaxLod().getAsDouble() > 0.0);
		int minFilter = sampler.getMinFilter() == FilterMode.LINEAR
			? (hasMipmaps ? GL11C.GL_LINEAR_MIPMAP_LINEAR : GL11C.GL_LINEAR)
			: (hasMipmaps ? GL11C.GL_NEAREST_MIPMAP_LINEAR : GL11C.GL_NEAREST);
		int magFilter = sampler.getMagFilter() == FilterMode.LINEAR ? GL11C.GL_LINEAR : GL11C.GL_NEAREST;
		int wrapS = sampler.getAddressModeU() == AddressMode.CLAMP_TO_EDGE ? GL13C.GL_CLAMP_TO_EDGE : GL11C.GL_REPEAT;
		int wrapT = sampler.getAddressModeV() == AddressMode.CLAMP_TO_EDGE ? GL13C.GL_CLAMP_TO_EDGE : GL11C.GL_REPEAT;

		// Celian: Nostalgia's voxel clouds turned into ribbed contour soup and I am blaming RenderPearl.
		// Ranni: ReloadableTexture puts NEAREST/REPEAT on GlSampler and leaves the GL texture at LINEAR defaults. Mirroring it once per reload fixes it cleanly.
		ShaderRenderSystem.texParameteri(textureId, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, minFilter);
		ShaderRenderSystem.texParameteri(textureId, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, magFilter);
		ShaderRenderSystem.texParameteri(textureId, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_S, wrapS);
		ShaderRenderSystem.texParameteri(textureId, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_T, wrapT);
	}

	private static int getTextureGlId(AbstractTexture texture, TextureManager textureManager) {
		if (texture != null && texture.getTexture() instanceof com.mojang.renderpearl.backend.opengl.GlTexture gl) {
			return gl.glId();
		}
		AbstractTexture missing = textureManager.getTexture(MissingTextureAtlasSprite.getLocation());
		if (missing != null && missing.getTexture() instanceof com.mojang.renderpearl.backend.opengl.GlTexture gl) {
			return gl.glId();
		}
		return 0;
	}

	public EnumMap<TextureStage, Object2ObjectMap<String, TextureAccess>> getCustomTextureIdMap() {
		return customTextureIdMap;
	}

	public Object2ObjectMap<String, TextureAccess> getCustomTextureIdMap(TextureStage stage) {
		return customTextureIdMap.getOrDefault(stage, Object2ObjectMaps.emptyMap());
	}

	public Object2ObjectMap<String, TextureAccess> getExtendedCustomTextures() {
		return extendedCustomTextures;
	}

	@Deprecated
	public Object2ObjectMap<String, TextureAccess> getIrisCustomTextures() {
		return getExtendedCustomTextures();
	}

	public TextureAccess getNoiseTexture() {
		return noise;
	}

	public void destroy() {
		ownedTextures.forEach(AbstractTexture::close);
		ownedRawTextures.forEach(GlTexture::destroy);
	}
}
