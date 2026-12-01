package net.pryzma.shader.shadows.frustum;

import org.joml.FrustumIntersection;

/**
 * Hierarchical and allocation-free box visibility contract for shadow frustums.
 */
public interface ShadowFrustum {
	/**
	 * Tests an axis-aligned column/region in world coordinates and returns
	 * {@link FrustumIntersection#OUTSIDE}, {@link FrustumIntersection#INSIDE},
	 * or {@link FrustumIntersection#INTERSECT}.
	 */
	int testColumnVisibility(float minX, float minY, float minZ, float maxX, float maxY, float maxZ);

	/**
	 * Tests an axis-aligned box in world coordinates without allocating or touching {@code AABB}.
	 */
	boolean isVisibleBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ);
}
