package net.pryzma.shader.pipeline.transform.parameter;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.helpers.Tri;
import net.pryzma.shader.pipeline.transform.Patch;
import net.pryzma.shader.shaderpack.texture.TextureStage;

import java.util.Set;

public abstract class GeometryInfoParameters extends Parameters {
	public final boolean hasGeometry;
	public final boolean hasTesselation;

	public GeometryInfoParameters(Patch patch, Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap, Set<String> textureOverrides, boolean hasGeometry, boolean hasTesselation) {
		super(patch, textureMap, textureOverrides);
		this.hasGeometry = hasGeometry;
		this.hasTesselation = hasTesselation;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + (hasGeometry ? 1231 : 1237);
		result = prime * result + (hasTesselation ? 1231 : 1237);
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
		GeometryInfoParameters other = (GeometryInfoParameters) obj;
		if (hasGeometry != other.hasGeometry)
			return false;
		return hasTesselation == other.hasTesselation;
	}
}
