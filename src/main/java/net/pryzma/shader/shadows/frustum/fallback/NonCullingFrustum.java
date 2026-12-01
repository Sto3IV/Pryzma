package net.pryzma.shader.shadows.frustum.fallback;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.pryzma.shader.shadows.frustum.ShadowFrustum;
import org.joml.FrustumIntersection;
import org.joml.Matrix4fc;
import org.joml.Matrix4f;

public class NonCullingFrustum extends Frustum implements ShadowFrustum {

	public NonCullingFrustum() {
		super(new Matrix4f(), new Matrix4f());
	}

	public NonCullingFrustum(final Matrix4f modelViewMatrix, final Matrix4f projectionMatrixForCulling) {
		super(modelViewMatrix, projectionMatrixForCulling);
	}

	// For Immersive Portals
	// NB: The shadow culling in Immersive Portals must be disabled, because when Advanced Shadow Frustum Culling
	//     is not active, we are at a point where we can make no assumptions how the shader pack uses the shadow
	//     pass beyond what it already tells us. So we cannot use any extra fancy culling methods.
	public boolean canDetermineInvisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		return false;
	}

	@Override
	public boolean isVisible(AABB box) {
		return true;
	}

	@Override
	public int testColumnVisibility(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		return FrustumIntersection.INSIDE;
	}

	@Override
	public boolean isVisibleBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		return true;
	}

	@Override
	public void prepare(double d, double e, double f) {
		super.prepare(d, e, f);
	}

}
