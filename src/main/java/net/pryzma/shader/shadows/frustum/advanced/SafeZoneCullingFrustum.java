package net.pryzma.shader.shadows.frustum.advanced;

import net.pryzma.shader.shadows.frustum.BoxCuller;
import net.minecraft.world.phys.AABB;
import org.joml.FrustumIntersection;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public class SafeZoneCullingFrustum extends AdvancedShadowCullingFrustum {
	private final BoxCuller distanceCuller;

	public SafeZoneCullingFrustum(Matrix4fc modelViewProjection, Matrix4fc shadowProjection, Vector3f shadowLightVectorFromOrigin, BoxCuller voxelCuller, BoxCuller distanceCuller) {
		super(modelViewProjection, shadowProjection, shadowLightVectorFromOrigin, voxelCuller);
		this.distanceCuller = distanceCuller;
	}

	@Override
	public void prepare(double cameraX, double cameraY, double cameraZ) {
		if (this.distanceCuller != null) {
			this.distanceCuller.setPosition(cameraX, cameraY, cameraZ);
		}
		super.prepare(cameraX, cameraY, cameraZ);
	}

	@Override
	public boolean isVisible(AABB aabb) {
		if (distanceCuller != null && distanceCuller.isCulled(aabb)) {
			return false;
		}

		if (boxCuller != null && !boxCuller.isCulled(aabb)) {
			return true;
		}

		return this.isVisible(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ) != 0;
	}

	@Override
	public int fastAabbTest(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		if (distanceCuller != null && distanceCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return 0;
		}

		if (boxCuller != null && !boxCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return 2;
		}

		return isVisible(minX, minY, minZ, maxX, maxY, maxZ);
	}

	@Override
	public boolean isVisibleBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		if (distanceCuller != null && distanceCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return false;
		}

		if (boxCuller != null && !boxCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return true;
		}

		return checkCornerVisibilityBool(
			(float) (minX - this.x),
			(float) (minY - this.y),
			(float) (minZ - this.z),
			(float) (maxX - this.x),
			(float) (maxY - this.y),
			(float) (maxZ - this.z)
		);
	}

	@Override
	public int testColumnVisibility(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		int distState = FrustumIntersection.INSIDE;
		if (distanceCuller != null) {
			distState = distanceCuller.intersectWorldAab(minX, minY, minZ, maxX, maxY, maxZ);
			if (distState == FrustumIntersection.OUTSIDE) {
				return FrustumIntersection.OUTSIDE;
			}
		}

		int safeState = FrustumIntersection.OUTSIDE;
		if (boxCuller != null) {
			safeState = boxCuller.intersectWorldAab(minX, minY, minZ, maxX, maxY, maxZ);
			if (safeState == FrustumIntersection.INSIDE && distState == FrustumIntersection.INSIDE) {
				return FrustumIntersection.INSIDE;
			}
		}

		int frustumState = checkCornerVisibility(
			(float) (minX - this.x),
			(float) (minY - this.y),
			(float) (minZ - this.z),
			(float) (maxX - this.x),
			(float) (maxY - this.y),
			(float) (maxZ - this.z)
		);
		if (frustumState == 0 && safeState == FrustumIntersection.OUTSIDE) {
			return FrustumIntersection.OUTSIDE;
		}
		if ((frustumState == 1 || safeState == FrustumIntersection.INSIDE)
			&& distState == FrustumIntersection.INSIDE) {
			return FrustumIntersection.INSIDE;
		}
		return FrustumIntersection.INTERSECT;
	}

}
