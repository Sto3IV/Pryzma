package net.pryzma.shader.pipeline.programs;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.pryzma.Pryzma;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.gl.blending.AlphaTest;
import net.pryzma.shader.gl.blending.AlphaTestFunction;
import net.pryzma.shader.gl.blending.AlphaTests;
import net.pryzma.shader.gl.state.FogMode;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.pipeline.transform.parameter.VanillaParameters.TerrainMode;
import net.pryzma.shader.shaderpack.loading.ProgramId;
import net.pryzma.shader.vertices.ShaderVertexFormats;

import java.util.Locale;

public enum ShaderKey {

	BASIC(ProgramId.Basic, AlphaTests.OFF, DefaultVertexFormat.POSITION, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	BASIC_COLOR(ProgramId.Basic, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXTURED(ProgramId.Textured, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_TEX, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXTURED_COLOR(ProgramId.Textured, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SPS(ProgramId.SpiderEyes, AlphaTests.OFF, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.PER_FRAGMENT, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	SKY_BASIC(ProgramId.SkyBasic, AlphaTests.OFF, DefaultVertexFormat.POSITION, FogMode.OFF, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	SKY_BASIC_COLOR(ProgramId.SkyBasic, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SKY_TEXTURED(ProgramId.SkyTextured, AlphaTests.OFF, DefaultVertexFormat.POSITION_TEX, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SKY_TEXTURED_COLOR(ProgramId.SkyTextured, AlphaTests.OFF, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	CLOUDS(ProgramId.Clouds, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_COLOR, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	CLOUDS_SODIUM(ProgramId.Clouds, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.CLOUDS, FogMode.PER_FRAGMENT, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TERRAIN_SOLID(ProgramId.TerrainSolid, AlphaTests.OFF, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.SEPARATE),
	TERRAIN_SOLID_MULTIDRAW(ProgramId.TerrainSolid, AlphaTests.OFF, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.MULTIDRAW),
	TERRAIN_CUTOUT(ProgramId.TerrainCutout, AlphaTests.HALF_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.SEPARATE),
	TERRAIN_CUTOUT_MULTIDRAW(ProgramId.TerrainCutout, AlphaTests.HALF_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.MULTIDRAW),
	TERRAIN_TRANSLUCENT(ProgramId.Water, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.SEPARATE),
	TERRAIN_TRANSLUCENT_MULTIDRAW(ProgramId.Water, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.MULTIDRAW),
	BLOCK_SOLID(ProgramId.TerrainSolid, AlphaTests.OFF, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	BLOCK_CUTOUT(ProgramId.TerrainCutout, AlphaTests.HALF_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	MOVING_BLOCK(ProgramId.Block, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_ALPHA(ProgramId.Entities, AlphaTests.VERTEX_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_SOLID(ProgramId.Entities, AlphaTests.OFF, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_SOLID_GLINT(ProgramId.Entities, AlphaTests.OFF, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_SOLID_DIFFUSE(ProgramId.Entities, AlphaTests.OFF, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	ENTITIES_SOLID_BRIGHT(ProgramId.Entities, AlphaTests.OFF, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	ENTITIES_CUTOUT(ProgramId.Entities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_CUTOUT_GLINT(ProgramId.Entities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_CUTOUT_GLINT_SPECIAL(ProgramId.Entities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY_GLINT_SPECIAL, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_CUTOUT_GLINT_ARMOR(ProgramId.Entities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	ENTITIES_CUTOUT_DIFFUSE(ProgramId.Entities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	ENTITIES_TRANSLUCENT(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	ENTITIES_TRANSLUCENT_GLINT(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	ENTITIES_TRANSLUCENT_GLINT_SPECIAL(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY_GLINT_SPECIAL, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	ENTITIES_EYES(ProgramId.SpiderEyes, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	ENTITIES_EYES_TRANS(ProgramId.SpiderEyes, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	HAND_CUTOUT(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_CUTOUT_GLINT(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_CUTOUT_GLINT_DIFFUSE(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_CUTOUT_GLINT_SPECIAL(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY_GLINT_SPECIAL, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_CUTOUT_GLINT_ARMOR(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_CUTOUT_BRIGHT(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	HAND_CUTOUT_DIFFUSE(ProgramId.Hand, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_TEXT(ProgramId.Hand, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_TEXT_TRANSLUCENT(ProgramId.HandWater, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_TEXT_INTENSITY(ProgramId.Hand, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_TRANSLUCENT(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_TRANSLUCENT_GLINT(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	HAND_TRANSLUCENT_GLINT_DIFFUSE(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_TRANSLUCENT_GLINT_SPECIAL(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY_GLINT_SPECIAL, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_TRANSLUCENT_GLINT_ARMOR(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	HAND_WATER_BRIGHT(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	HAND_WATER_DIFFUSE(ProgramId.HandWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	LIGHTNING(ProgramId.Lightning, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	LEASH(ProgramId.Basic, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXT_BG(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	PARTICLES(ProgramId.Particles, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.PARTICLE, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	PARTICLES_TRANS(ProgramId.ParticlesTrans, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.PARTICLE, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	WEATHER(ProgramId.Weather, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.PARTICLE, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	CRUMBLING(ProgramId.DamagedBlock, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	TEXT(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXT_INTENSITY(ProgramId.EntitiesTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXT_BE(ProgramId.BlockTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	TEXT_INTENSITY_BE(ProgramId.BlockTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.GLYPH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	BLOCK_ENTITY(ProgramId.Block, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	BLOCK_ENTITY_BRIGHT(ProgramId.Block, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	BLOCK_ENTITY_DIFFUSE(ProgramId.Block, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	BE_TRANSLUCENT(ProgramId.BlockTrans, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.PER_VERTEX, LightingModel.DIFFUSE_LM,
            Patch.VANILLA),
	BEACON(ProgramId.BeaconBeam, AlphaTests.OFF, DefaultVertexFormat.BLOCK, FogMode.PER_FRAGMENT, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	GLINT(ProgramId.ArmorGlint, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_TEX, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	LINES(ProgramId.Line, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	MEKANISM_FLAME(ProgramId.SpiderEyes, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.PER_VERTEX, LightingModel.LIGHTMAP,
            Patch.VANILLA),

	// Note: These must be at the very end (NewWorldRenderingPipeline implementation details)
	SHADOW_TERRAIN_CUTOUT(ProgramId.ShadowCutout, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.SEPARATE),
	SHADOW_TERRAIN_CUTOUT_MULTIDRAW(ProgramId.ShadowCutout, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.MULTIDRAW),
	SHADOW_TRANSLUCENT(ProgramId.ShadowWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.SEPARATE),
	SHADOW_TRANSLUCENT_MULTIDRAW(ProgramId.ShadowWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA, TerrainMode.MULTIDRAW),
	SHADOW_BLOCK_CUTOUT(ProgramId.ShadowCutout, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_BLOCK_TRANSLUCENT(ProgramId.ShadowWater, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.TERRAIN, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_ENTITIES_CUTOUT(ProgramId.ShadowEntities, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_BLOCK(ProgramId.ShadowBlock, AlphaTests.ONE_TENTH_ALPHA, ShaderVertexFormats.ENTITY, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_BEACON_BEAM(ProgramId.ShadowEntities, AlphaTests.OFF, DefaultVertexFormat.BLOCK, FogMode.OFF, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	SHADOW_BASIC(ProgramId.Shadow, AlphaTests.OFF, DefaultVertexFormat.POSITION, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_BASIC_COLOR(ProgramId.Shadow, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_TEX(ProgramId.Shadow, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_TEX, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_TEX_COLOR(ProgramId.Shadow, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_CLOUDS(ProgramId.Shadow, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_LINES(ProgramId.Shadow, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_LEASH(ProgramId.Shadow, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_LIGHTNING(ProgramId.ShadowLightning, AlphaTests.OFF, DefaultVertexFormat.POSITION_COLOR, FogMode.OFF, LightingModel.FULLBRIGHT,
            Patch.VANILLA),
	SHADOW_PARTICLES(ProgramId.Shadow, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.PARTICLE, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_TEXT(ProgramId.ShadowEntities, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.GLYPH, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_TEXT_BG(ProgramId.ShadowEntities, AlphaTests.NON_ZERO_ALPHA, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	SHADOW_TEXT_INTENSITY(ProgramId.ShadowEntities, AlphaTests.NON_ZERO_ALPHA, ShaderVertexFormats.GLYPH, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA),
	MEKANISM_FLAME_SHADOW(ProgramId.ShadowEntities, AlphaTests.ONE_TENTH_ALPHA, DefaultVertexFormat.POSITION_TEX_COLOR, FogMode.OFF, LightingModel.LIGHTMAP,
            Patch.VANILLA);

	private final ProgramId program;
	private final AlphaTest alphaTest;
	private final VertexFormat vertexFormat;
	private final FogMode fogMode;
	private final LightingModel lightingModel;
    public final Patch patch;
	private final TerrainMode terrainMode;

    ShaderKey(ProgramId program, AlphaTest alphaTest, VertexFormat vertexFormat, FogMode fogMode, LightingModel lightingModel, Patch patch) {
		this(program, alphaTest, vertexFormat, fogMode, lightingModel, patch, TerrainMode.NONE);
	}

    ShaderKey(ProgramId program, AlphaTest alphaTest, VertexFormat vertexFormat, FogMode fogMode, LightingModel lightingModel, Patch patch, TerrainMode terrainMode) {
		this.program = program;
		this.alphaTest = alphaTest;
		this.vertexFormat = vertexFormat;
		this.fogMode = fogMode;
		this.lightingModel = lightingModel;
        this.patch = patch;
		this.terrainMode = terrainMode;
	}

	public TerrainMode getTerrainMode() {
		return terrainMode;
	}

	public ProgramId getProgram() {
		return program;
	}

	public AlphaTest getAlphaTest() {
		return alphaTest;
	}

	public VertexFormat getVertexFormat() {
		return vertexFormat;
	}

	public FogMode getFogMode() {
		return fogMode;
	}

	public boolean isIntensity() {
		return this == TEXT_INTENSITY || this == TEXT_INTENSITY_BE || this == SHADOW_TEXT_INTENSITY;
	}

	public String getName() {
		return toString().toLowerCase(Locale.ROOT);
	}

	public boolean isShadow() {
		return this.getProgram() == ProgramId.Shadow
			|| this.getProgram() == ProgramId.ShadowCutout
			|| this.getProgram() == ProgramId.ShadowWater
			|| this.getProgram() == ProgramId.ShadowSolid
			|| this.getProgram() == ProgramId.ShadowEntities
			|| this.getProgram() == ProgramId.ShadowLightning
			|| this.getProgram() == ProgramId.ShadowBlock;
	}

	public boolean hasDiffuseLighting() {
		return lightingModel == LightingModel.DIFFUSE || lightingModel == LightingModel.DIFFUSE_LM;
	}

	public boolean shouldIgnoreLightmap() {
		return lightingModel == LightingModel.FULLBRIGHT || lightingModel == LightingModel.DIFFUSE;
	}

	public boolean isGlint() {
		return switch (this) {
			case GLINT, ENTITIES_CUTOUT_GLINT, ENTITIES_CUTOUT_GLINT_ARMOR, ENTITIES_TRANSLUCENT_GLINT, ENTITIES_SOLID_GLINT,
				ENTITIES_CUTOUT_GLINT_SPECIAL, ENTITIES_TRANSLUCENT_GLINT_SPECIAL, HAND_CUTOUT_GLINT, HAND_TRANSLUCENT_GLINT,
				HAND_CUTOUT_GLINT_DIFFUSE, HAND_TRANSLUCENT_GLINT_DIFFUSE, HAND_CUTOUT_GLINT_SPECIAL, HAND_TRANSLUCENT_GLINT_SPECIAL,
				HAND_CUTOUT_GLINT_ARMOR, HAND_TRANSLUCENT_GLINT_ARMOR -> true;
			default -> false;
		};
	}

	public boolean isText() {
		return this.name().contains("TEXT");
	}

	enum LightingModel {
		FULLBRIGHT,
		LIGHTMAP,
		DIFFUSE,
		DIFFUSE_LM
	}

	public static ShaderKey findBestMatch(RenderPipeline pipeline, ProgramId programId) {
		boolean hasAlphaTest = false;
		if (pipeline.getShaderDefines().values().containsKey("ALPHA_CUTOUT")) {
			hasAlphaTest = true;
		}

		if (hasAlphaTest) {
			for (ShaderKey key : ShaderKey.values()) {
				if (programId == key.getProgram() && pipeline.getVertexFormatBinding(0) == key.vertexFormat && key.alphaTest.reference() > 0.01f && key.alphaTest.function() != AlphaTestFunction.NEVER) {
					Pryzma.LOGGER.warn("Found perfect program match for " + pipeline.getLocation() + ": " + key);
					return key;
				}
			}
		}

		for (ShaderKey key : ShaderKey.values()) {
			if (programId == key.getProgram() && pipeline.getVertexFormatBinding(0) == key.vertexFormat) {
				Pryzma.LOGGER.warn("Found okay program match for " + pipeline.getLocation() + ": " + key);
				return key;
			}
		}

		if (hasAlphaTest) {
			for (ShaderKey key : ShaderKey.values()) {
				if (programId == key.getProgram() && key.alphaTest.reference() > 0.01f && key.alphaTest.function() != AlphaTestFunction.NEVER) {
					Pryzma.LOGGER.warn("Found fine program match for " + pipeline.getLocation() + ": " + key);
					return key;
				}
			}
		}

		for (ShaderKey key : ShaderKey.values()) {
			if (programId == key.getProgram()) {
				Pryzma.LOGGER.warn("Found *decent* program match for " + pipeline.getLocation() + ": " + key);
				return key;
			}
		}

		Pryzma.LOGGER.warn("Somehow couldn't find any match for " + pipeline.getLocation());
		return null;
	}
}
