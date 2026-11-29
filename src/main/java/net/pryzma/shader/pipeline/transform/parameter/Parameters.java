package net.pryzma.shader.pipeline.transform.parameter;

import io.github.douira.glsl_transformer.ast.transform.JobParameters;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.pryzma.shader.gl.blending.AlphaTest;
import net.pryzma.shader.gl.blending.AlphaTests;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.helpers.Tri;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.pipeline.transform.PatchShaderType;
import net.pryzma.shader.shaderpack.texture.TextureStage;

import java.util.Set;

public abstract class Parameters implements JobParameters {
	public final Patch patch;
	private final Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap;
	private final Set<String> textureOverrides;
	public PatchShaderType type; // may only be set by TransformPatcher
	public String name; // set by TransformPatcher

	public Parameters(Patch patch, Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap) {
		this(patch, textureMap, Set.of());
	}

	public Parameters(Patch patch, Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap, Set<String> textureOverrides) {
		this.patch = patch;
		this.textureMap = textureMap;
		this.textureOverrides = Set.copyOf(textureOverrides);
	}

	public AlphaTest getAlphaTest() {
		return AlphaTests.OFF;
	}

	public abstract TextureStage getTextureStage();

	public Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> getTextureMap() {
		return textureMap;
	}

	public Set<String> getTextureOverrides() {
		return textureOverrides;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((patch == null) ? 0 : patch.hashCode());
		result = prime * result + ((textureMap == null) ? 0 : textureMap.hashCode());
		result = prime * result + ((textureOverrides == null) ? 0 : textureOverrides.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Parameters other = (Parameters) obj;
		if (patch != other.patch)
			return false;
		if (textureMap == null) {
			if (other.textureMap != null)
				return false;
		} else if (!textureMap.equals(other.textureMap))
			return false;
		if (textureOverrides == null) {
			if (other.textureOverrides != null)
				return false;
		} else if (!textureOverrides.equals(other.textureOverrides))
			return false;
		return true;
	}
}
