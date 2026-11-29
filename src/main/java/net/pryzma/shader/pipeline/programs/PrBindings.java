package net.pryzma.shader.pipeline.programs;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.renderer.BindGroupLayouts;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL31C;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PrBindings {
	public static final int RESOURCE_COUNT = 32;

	public static final int ALBEDO_TEXTURE = 0;
	public static final int OVERLAY_TEXTURE = 1;
	public static final int LIGHTMAP_TEXTURE = 2;
	public static final int AUX_TEXTURE = 3;

	public static final int DYNAMIC_TRANSFORMS = 0;
	public static final int CLOUD_INFO = 1;
	public static final int PROJECTION = 2;
	public static final int GLOBALS = 3;
	public static final int FOG = 4;
	public static final int LIGHTING = 5;
	public static final int PUSH_CONSTANTS = 6;
	public static final int CHUNK_SECTION = 7;
	public static final int SODIUM_GLOBALS = 0;

	private PrBindings() {
	}

	private static final class CanonicalHolder {
		static final List<BindGroupLayout.UniformDescription> UNIFORMS;
		static final Object2IntMap<String> INDICES;

		static {
			Map<String, BindGroupLayout.UniformDescription> merged = new LinkedHashMap<>();
			addLayout(merged, BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2);
			addLayout(merged, BindGroupLayouts.CLOUD_INFO);
			addLayout(merged, BindGroupLayouts.DYNAMIC_TRANSFORMS);
			addLayout(merged, BindGroupLayouts.TERRAIN_INFO);
			addLayout(merged, BindGroupLayouts.CHUNK_SECTION);
			addLayout(merged, BindGroupLayouts.PROJECTION);
			addLayout(merged, BindGroupLayouts.GLOBALS);
			addLayout(merged, BindGroupLayouts.FOG);
			addLayout(merged, BindGroupLayouts.LIGHTING);

			List<BindGroupLayout.UniformDescription> list = List.copyOf(merged.values());
			Object2IntOpenHashMap<String> indices = new Object2IntOpenHashMap<>(list.size());
			indices.defaultReturnValue(-1);
			for (int i = 0; i < list.size(); i++) {
				indices.put(list.get(i).name(), i);
			}
			UNIFORMS = list;
			INDICES = Object2IntMaps.unmodifiable(indices);
		}

		private static void addLayout(Map<String, BindGroupLayout.UniformDescription> merged, BindGroupLayout layout) {
			for (BindGroupLayout.UniformDescription desc : layout.uniforms()) {
				merged.putIfAbsent(desc.name(), desc);
			}
		}
	}

	public static List<BindGroupLayout.UniformDescription> canonicalUniforms() {
		return CanonicalHolder.UNIFORMS;
	}

	public static Object2IntMap<String> canonicalUniformIndices() {
		return CanonicalHolder.INDICES;
	}

	public static void apply(int program) {
		if (GL20C.glGetProgrami(program, GL20C.GL_LINK_STATUS) == GL20C.GL_FALSE) {
			return;
		}

		bindUniformBlocks(program, DYNAMIC_TRANSFORMS, "iris_DynamicTransforms", "iris_TerrainUniform", "DynamicTransforms", "TerrainUniform");
		bindUniformBlocks(program, CLOUD_INFO, "iris_CloudInfo", "CloudInfo");
		bindUniformBlocks(program, PROJECTION, "iris_Projection", "Projection");
		bindUniformBlocks(program, GLOBALS, "iris_Globals", "Globals");
		bindUniformBlocks(program, FOG, "iris_Fog", "Fog");
		bindUniformBlocks(program, LIGHTING, "iris_Lighting", "Lighting");
		bindUniformBlocks(program, PUSH_CONSTANTS, "iris_SodiumPushConstants");
		bindUniformBlocks(program, CHUNK_SECTION, "iris_ChunkSection", "ChunkSection");
		bindUniformBlocks(program, SODIUM_GLOBALS, "u_Globals");

		int previousProgram = GL20C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
		GlStateManager._glUseProgram(program);
		try {
			bindSamplers(program, ALBEDO_TEXTURE, "tex", "texture", "gtexture", "u_MainSampler", "Sampler0", "u_BlockTex");
			bindSamplers(program, OVERLAY_TEXTURE, "iris_overlay", "Sampler1");
			bindSamplers(program, LIGHTMAP_TEXTURE, "lightmap", "Sampler2", "u_LightTex");
			bindSamplers(program, AUX_TEXTURE, "CloudFaces", "u_SectionTimeInfo");
		} finally {
			GlStateManager._glUseProgram(previousProgram);
		}
	}

	private static void bindUniformBlocks(int program, int binding, String... names) {
		for (String name : names) {
			int index = GL31C.glGetUniformBlockIndex(program, name);
			if (index != GL31C.GL_INVALID_INDEX) {
				GL31C.glUniformBlockBinding(program, index, binding);
			}
		}
	}

	private static void bindSamplers(int program, int binding, String... names) {
		for (String name : names) {
			int location = GlStateManager._glGetUniformLocation(program, name);
			if (location >= 0) {
				GlStateManager._glUniform1i(location, binding);
			}
		}
	}
}
