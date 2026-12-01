package net.pryzma.shader.shadows.frustum.advanced;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.VMOption;
import net.pryzma.shader.shadows.frustum.BoxCuller;
import net.pryzma.shader.shadows.frustum.ShadowFrustum;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.joml.FrustumIntersection;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.lang.management.ManagementFactory;

/**
 * A Frustum implementation that derives a tightly-fitted shadow pass frustum based on the player's camera frustum and
 * an assumption that the shadow map will only be sampled for the purposes of direct shadow casting, volumetric lighting,
 * and similar effects, but notably not sun-bounce GI or similar effects.
 *
 * <p>The key idea of this algorithm is that if you are looking at the sun, something behind you cannot directly cast
 * a shadow on things visible to you. It's clear why this wouldn't work for sun-bounce GI, since with sun-bounce GI an
 * object behind you could cause light to bounce on to things visible to you.</p>
 *
 * <p>Derived from L. Spiro's clever algorithm & helpful diagrams described in a two-part blog tutorial:</p>
 *
 * <ul>
 * <li><a href="http://lspiroengine.com/?p=153">Tutorial: Tightly Culling Shadow Casters for Directional Lights (Part 1)</a></li>
 * <li><a href="http://lspiroengine.com/?p=187">Tutorial: Tightly Culling Shadow Casters for Directional Lights (Part 2)</a></li>
 * </ul>
 *
 * <p>Notable changes include switching out some of the sub-algorithms for computing the "extruded" edge planes to ones that
 * are not sensitive to the specific internal ordering of planes and corners, in order to avoid potential bugs at the
 * cost of slightly more computations.</p>
 */
public class AdvancedShadowCullingFrustum extends Frustum implements ShadowFrustum {
	private static final int MAX_CLIPPING_PLANES = 13;
	protected final BoxCuller boxCuller;
	private final float[] planeX = new float[MAX_CLIPPING_PLANES];
	private final float[] planeY = new float[MAX_CLIPPING_PLANES];
	private final float[] planeZ = new float[MAX_CLIPPING_PLANES];
	private final float[] planeW = new float[MAX_CLIPPING_PLANES];
	private final Vector3f shadowLightVectorFromOrigin;
	// The center coordinates of this frustum.
	public double x;
	public double y;
	public double z;
	private int planeCount = 0;

	public AdvancedShadowCullingFrustum(Matrix4fc modelViewProjection, Matrix4fc shadowProjection, Vector3f shadowLightVectorFromOrigin,
										BoxCuller boxCuller) {
		// We're overriding all of the methods, don't pass any matrices down.
		super(new org.joml.Matrix4f(), new org.joml.Matrix4f());

		/*
			testing code, please ignore
			System.out.println(shadowProjection.toString(NumberFormat.getNumberInstance()));
			System.out.println(modelViewProjection.toString(NumberFormat.getNumberInstance()));
		 */

		this.shadowLightVectorFromOrigin = shadowLightVectorFromOrigin;
		BaseClippingPlanes baseClippingPlanes = new BaseClippingPlanes(modelViewProjection);

		boolean[] isBack = addBackPlanes(baseClippingPlanes);
		addEdgePlanes(baseClippingPlanes, isBack);

		this.boxCuller = boxCuller;
	}

	private void addPlane(float px, float py, float pz, float pw) {
		int idx = planeCount++;
		planeX[idx] = px;
		planeY[idx] = py;
		planeZ[idx] = pz;
		planeW[idx] = pw;
	}

	/**
	 * Adds the back planes of the player's view frustum from the perspective of the shadow light.
	 * This can eliminate many chunks, especially if the player is staring at the shadow light
	 * (sun / moon).
	 */
	private boolean[] addBackPlanes(BaseClippingPlanes baseClippingPlanes) {
		Vector4f[] planes = baseClippingPlanes.getPlanes();
		boolean[] isBack = new boolean[planes.length];

		for (int planeIndex = 0; planeIndex < planes.length; planeIndex++) {
			Vector4f plane = planes[planeIndex];
			Vector3f planeNormal = truncate(plane);

			// Find back planes by looking for planes with a normal vector that points
			// in the same general direction as the vector pointing from the origin to the shadow light
			//
			// That is, the angle between those two vectors is less than or equal to 90 degrees,
			// meaning that the dot product is positive or zero.

			float dot = planeNormal.dot(shadowLightVectorFromOrigin);

			boolean back = dot > 0.0;
			boolean edge = dot == 0.0;

			// TODO: audit behavior when the dot product is zero
			isBack[planeIndex] = back;

			if (back || edge) {
				addPlane(plane.x, plane.y, plane.z, plane.w);
			}
		}

		return isBack;
	}

	private void addEdgePlanes(BaseClippingPlanes baseClippingPlanes, boolean[] isBack) {
		Vector4f[] planes = baseClippingPlanes.getPlanes();

		for (int planeIndex = 0; planeIndex < planes.length; planeIndex++) {
			if (!isBack[planeIndex]) {
				continue;
			}

			Vector4f plane = planes[planeIndex];

			NeighboringPlaneSet neighbors = NeighboringPlaneSet.forPlane(planeIndex);

			if (!isBack[neighbors.plane0()]) {
				addEdgePlane(plane, planes[neighbors.plane0()]);
			}

			if (!isBack[neighbors.plane1()]) {
				addEdgePlane(plane, planes[neighbors.plane1()]);
			}

			if (!isBack[neighbors.plane2()]) {
				addEdgePlane(plane, planes[neighbors.plane2()]);
			}

			if (!isBack[neighbors.plane3()]) {
				addEdgePlane(plane, planes[neighbors.plane3()]);
			}
		}
	}

	private Vector3f truncate(Vector4f base) {
		return new Vector3f(base.x(), base.y(), base.z());
	}

	private Vector4f extend(Vector3f base, float w) {
		return new Vector4f(base.x(), base.y(), base.z(), w);
	}

	private float lengthSquared(Vector3f v) {
		float x = v.x();
		float y = v.y();
		float z = v.z();

		return x * x + y * y + z * z;
	}

	private Vector3f cross(Vector3f first, Vector3f second) {
		Vector3f result = new Vector3f(first.x(), first.y(), first.z());
		result.cross(second);

		return result;
	}

	private void addEdgePlane(Vector4f backPlane4, Vector4f frontPlane4) {
		Vector3f backPlaneNormal = truncate(backPlane4);
		Vector3f frontPlaneNormal = truncate(frontPlane4);

		// vector along the intersection of the two planes
		Vector3f intersection = cross(backPlaneNormal, frontPlaneNormal);

		// compute edge plane normal, we want the normal vector of the edge plane
		// to always be perpendicular to the shadow light vector (since that's
		// what makes it an edge plane!)
		Vector3f edgePlaneNormal = cross(intersection, shadowLightVectorFromOrigin);

		// At this point, we have a normal vector for our new edge plane, but we don't
		// have a value for distance (d). We can solve for it with a little algebra,
		// given that we want all 3 planes to intersect at a line.

		// Given the following system of equations:
		// a₁x + b₁y + c₁z = d₁
		// a₂x + b₂y + c₂z = d₂
		// a₃x + b₃y + c₃z = d₃
		//
		// Solve for -d₃, if a₁, b₁, c₁, -d₁, a₂, b₂, c₂, -d₂, a₃, b₃, and c₃ are all known, such that
		// the 3 planes formed by the corresponding 3 plane equations intersect at a line.

		// First, we need to pick a point along the intersection line between our planes.
		// Unfortunately, we don't have a complete line - only its vector.
		//
		// Fortunately, we can compute that point. If we create a plane passing through the origin
		// with a normal vector parallel to the intersection line, then the intersection
		// of all 3 planes will be a point on the line of intersection between the two planes we care about.
		Vector3f point;

		{
			// "Line of intersection between two planes"
			// https://stackoverflow.com/a/32410473 by ideasman42, CC BY-SA 3.0
			// (a modified version of "Intersection of 2-planes" from Graphics Gems 1, page 305

			// NB: We can assume that the intersection vector has a non-zero length.
			Vector3f ixb = cross(intersection, backPlaneNormal);
			Vector3f fxi = cross(frontPlaneNormal, intersection);

			ixb.mul(-frontPlane4.w());
			fxi.mul(-backPlane4.w());

			ixb.add(fxi);

			point = ixb;
			point.mul(1.0F / lengthSquared(intersection));
		}

		// Now that we have a point and a normal vector, we can make a plane.

		Vector4f plane;

		{
			// dot(normal, (x, y, z) - point) = 0
			// a(x - point.x) + b(y - point.y) + c(z - point.z) = 0
			// d = a * point.x + b * point.y + c * point.z = dot(normal, point)
			// w = -d

			float d = edgePlaneNormal.dot(point);
			float w = -d;

			plane = extend(edgePlaneNormal, w);
		}

		// Check and make sure our point is actually on all 3 planes.
		// This can be removed in production but it's good to check for now while we're still testing.
		/*{
			float dp0 = plane.dotProduct(extend(point, 1.0F));
			float dp1 = frontPlane4.dotProduct(extend(point, 1.0F));
			float dp2 = backPlane4.dotProduct(extend(point, 1.0F));

			if (Math.abs(dp0) > 0.0005) {
				throw new IllegalStateException("dp0 should be zero, but was " + dp0);
			}

			if (Math.abs(dp1) > 0.0005) {
				throw new IllegalStateException("dp1 should be zero, but was " + dp1);
			}

			if (Math.abs(dp2) > 0.0005) {
				throw new IllegalStateException("dp2 should be zero, but was " + dp2);
			}
		}*/

		addPlane(plane.x, plane.y, plane.z, plane.w);
	}

	// Note: These functions are copied & modified from the vanilla Frustum class.
	@Override
	public void prepare(double cameraX, double cameraY, double cameraZ) {
		if (this.boxCuller != null) {
			boxCuller.setPosition(cameraX, cameraY, cameraZ);
		}

		this.x = cameraX;
		this.y = cameraY;
		this.z = cameraZ;
	}

	@Override
	public boolean isVisible(AABB aabb) {
		if (boxCuller != null && boxCuller.isCulled(aabb)) {
			return false;
		}

		return checkCornerVisibilityBool(
			(float) (aabb.minX - this.x),
			(float) (aabb.minY - this.y),
			(float) (aabb.minZ - this.z),
			(float) (aabb.maxX - this.x),
			(float) (aabb.maxY - this.y),
			(float) (aabb.maxZ - this.z)
		);
	}

	@Override
	public boolean isVisibleBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		if (boxCuller != null && boxCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return false;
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
		int boxState = FrustumIntersection.INSIDE;
		if (boxCuller != null) {
			boxState = boxCuller.intersectWorldAab(minX, minY, minZ, maxX, maxY, maxZ);
			if (boxState == FrustumIntersection.OUTSIDE) {
				return FrustumIntersection.OUTSIDE;
			}
		}

		// Celian: SafeZoneCullingFrustum uses != 0 on checkCornerVisibility while testColumnVisibility uses JOML FrustumIntersection.
		// Ranni: Touch the 0/1/2 return contract inside checkCornerVisibility again and SafeZone silently marks OUTSIDE chunks visible. Leave this mapping alone.
		int frustumState = checkCornerVisibility(
			(float) (minX - this.x),
			(float) (minY - this.y),
			(float) (minZ - this.z),
			(float) (maxX - this.x),
			(float) (maxY - this.y),
			(float) (maxZ - this.z)
		);
		if (frustumState == 0) {
			return FrustumIntersection.OUTSIDE;
		}
		return (frustumState == 1 && boxState == FrustumIntersection.INSIDE)
			? FrustumIntersection.INSIDE
			: FrustumIntersection.INTERSECT;
	}

	// Fast AABB intersection test
	public int fastAabbTest(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		if (boxCuller != null && boxCuller.isCulled(minX, minY, minZ, maxX, maxY, maxZ)) {
			return 0;
		}

		return isVisible(minX, minY, minZ, maxX, maxY, maxZ);
	}

	// For Immersive Portals
	// TODO: Figure out if IP culling can somehow be compatible with PryzmaShaders culling.
	public boolean canDetermineInvisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		return false;
	}

	protected int isVisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		float f = (float) (minX - this.x);
		float g = (float) (minY - this.y);
		float h = (float) (minZ - this.z);
		float i = (float) (maxX - this.x);
		float j = (float) (maxY - this.y);
		float k = (float) (maxZ - this.z);
		return this.checkCornerVisibility(f, g, h, i, j, k);
	}

	private static final boolean FMA_SUPPORT;

	static {
		// Automatically enable `joml.useMathFma` system property if JVM UseFMA is enabled.
		// The JVM will automatically enable the UseFMA vm option if the cpu supports it.
		// Thanks to kunzite for making me aware of this.
		final HotSpotDiagnosticMXBean hotSpotDiagnostic = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
		if (hotSpotDiagnostic == null) {
			FMA_SUPPORT = false;
		} else {
			final VMOption useFMAVMOption = hotSpotDiagnostic.getVMOption("UseFMA");
			FMA_SUPPORT = Boolean.parseBoolean(useFMAVMOption.getValue());
		}
	}

	private static float safeFMA(float a, float b, float c) {
		return a * b + c;
	}

	/**
	 * Checks corner visibility.
	 *
	 * @param minX Minimum X value of the AABB.
	 * @param minY Minimum Y value of the AABB.
	 * @param minZ Minimum Z value of the AABB.
	 * @param maxX Maximum X value of the AABB.
	 * @param maxY Maximum Y value of the AABB.
	 * @param maxZ Maximum Z value of the AABB.
	 * @return 0 if nothing is visible, 1 if everything is visible, 2 if only some corners are visible.
	 */
	protected int checkCornerVisibility(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		boolean inside = true;
		final float[] px = this.planeX;
		final float[] py = this.planeY;
		final float[] pz = this.planeZ;
		final float[] pw = this.planeW;
		final int count = this.planeCount;

		if (FMA_SUPPORT) {
			for (int i = 0; i < count; ++i) {
				float a = px[i], b = py[i], c = pz[i], d = pw[i];
				float outX = (a < 0) ? minX : maxX;
				float outY = (b < 0) ? minY : maxY;
				float outZ = (c < 0) ? minZ : maxZ;

				if (Math.fma(a, outX, Math.fma(b, outY, c * outZ)) < -d) {
					return 0;
				}
				if (inside) {
					inside = Math.fma(a, (a < 0 ? maxX : minX),
						Math.fma(b, (b < 0 ? maxY : minY),
							Math.fma(c, (c < 0 ? maxZ : minZ), d))) >= 0;
				}
			}
		} else {
			for (int i = 0; i < count; ++i) {
				float a = px[i], b = py[i], c = pz[i], d = pw[i];
				float outX = (a < 0) ? minX : maxX;
				float outY = (b < 0) ? minY : maxY;
				float outZ = (c < 0) ? minZ : maxZ;

				if (safeFMA(a, outX, safeFMA(b, outY, c * outZ)) < -d) {
					return 0;
				}
				if (inside) {
					inside = safeFMA(a, (a < 0 ? maxX : minX),
						safeFMA(b, (b < 0 ? maxY : minY),
							safeFMA(c, (c < 0 ? maxZ : minZ), d))) >= 0;
				}
			}
		}

		return inside ? 1 : 2;
	}

	/**
	 * Checks corner visibility.
	 *
	 * @param minX Minimum X value of the AABB.
	 * @param minY Minimum Y value of the AABB.
	 * @param minZ Minimum Z value of the AABB.
	 * @param maxX Maximum X value of the AABB.
	 * @param maxY Maximum Y value of the AABB.
	 * @param maxZ Maximum Z value of the AABB.
	 * @return true if visible, false if not.
	 */
	public boolean checkCornerVisibilityBool(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		final float[] px = this.planeX;
		final float[] py = this.planeY;
		final float[] pz = this.planeZ;
		final float[] pw = this.planeW;
		final int count = this.planeCount;

		if (FMA_SUPPORT) {
			for (int i = 0; i < count; ++i) {
				float a = px[i], b = py[i], c = pz[i];
				float outX = (a < 0) ? minX : maxX;
				float outY = (b < 0) ? minY : maxY;
				float outZ = (c < 0) ? minZ : maxZ;

				if (Math.fma(a, outX, Math.fma(b, outY, c * outZ)) < -pw[i]) {
					return false;
				}
			}
		} else {
			for (int i = 0; i < count; ++i) {
				float a = px[i], b = py[i], c = pz[i];
				float outX = (a < 0) ? minX : maxX;
				float outY = (b < 0) ? minY : maxY;
				float outZ = (c < 0) ? minZ : maxZ;

				if (safeFMA(a, outX, safeFMA(b, outY, c * outZ)) < -pw[i]) {
					return false;
				}
			}
		}

		return true;
	}

}
