package net.pryzma.shader.pipeline.transform.parameter;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.pryzma.shader.gl.blending.AlphaTest;
import net.pryzma.shader.gl.state.ShaderAttributeInputs;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.helpers.Tri;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.shaderpack.texture.TextureStage;

import java.util.Set;

public class VanillaParameters extends GeometryInfoParameters {
	public enum TerrainMode {
		NONE,
		SEPARATE,
		MULTIDRAW
	}

	public final AlphaTest alpha;
	public final ShaderAttributeInputs inputs;
	public final boolean hasChunkOffset;
	public final TerrainMode terrainMode;
	private final boolean isLines;
	private final boolean isClouds;
	// WARNING: adding new fields requires updating hashCode and equals methods!

	public VanillaParameters(
		Patch patch,
		Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap,
		Set<String> textureOverrides,
		AlphaTest alpha, boolean isLines, boolean isClouds, boolean hasChunkOffset, TerrainMode terrainMode, ShaderAttributeInputs inputs, boolean hasGeometry, boolean hasTesselation) {
		super(patch, textureMap, textureOverrides, hasGeometry, hasTesselation);
		this.alpha = alpha;
		this.isLines = isLines;
		this.isClouds = isClouds;
		this.hasChunkOffset = hasChunkOffset;
		this.terrainMode = terrainMode;
		this.inputs = inputs;
	}

	public boolean isLines() {
		return isLines;
	}

	public boolean isClouds() {
		return isClouds;
	}

	@Override
	public AlphaTest getAlphaTest() {
		return alpha;
	}

	@Override
	public TextureStage getTextureStage() {
		return TextureStage.GBUFFERS_AND_SHADOW;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((alpha == null) ? 0 : alpha.hashCode());
		result = prime * result + ((inputs == null) ? 0 : inputs.hashCode());
		result = prime * result + (hasChunkOffset ? 1231 : 1237);
		result = prime * result + ((terrainMode == null) ? 0 : terrainMode.hashCode());
		result = prime * result + (isLines ? 1231 : 1237);
		result = prime * result + (isClouds ? 1231 : 1237);
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (!super.equals(obj))
			return false;
		if (getClass() != obj.getClass())
			return false;
		VanillaParameters other = (VanillaParameters) obj;
		if (alpha == null) {
			if (other.alpha != null)
				return false;
		} else if (!alpha.equals(other.alpha))
			return false;
		if (inputs == null) {
			if (other.inputs != null)
				return false;
		} else if (!inputs.equals(other.inputs))
			return false;
		if (hasChunkOffset != other.hasChunkOffset)
			return false;
		if (terrainMode != other.terrainMode)
			return false;
		if (isLines != other.isLines)
			return false;
		return isClouds == other.isClouds;
	}
}
