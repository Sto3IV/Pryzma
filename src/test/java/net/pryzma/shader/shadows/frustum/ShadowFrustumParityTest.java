package net.pryzma.shader.shadows.frustum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.pryzma.shader.shadows.frustum.advanced.AdvancedShadowCullingFrustum;
import net.pryzma.shader.shadows.frustum.advanced.SafeZoneCullingFrustum;
import net.pryzma.shader.shadows.frustum.fallback.BoxCullingFrustum;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

class ShadowFrustumParityTest {
	@Test
	void hierarchicalColumnVisibilityIsSoundAgainstSectionBounds() {
		Random random = new Random(20261130L);
		Matrix4f shadowProj = new Matrix4f().ortho(-128.0f, 128.0f, -128.0f, 128.0f, -256.0f, 256.0f);

		for (int trial = 0; trial < 8; trial++) {
			float yaw = random.nextFloat() * (float) (Math.PI * 2.0);
			float pitch = (random.nextFloat() - 0.5f) * 1.4f;
			Matrix4f view = new Matrix4f().identity()
				.rotateX(pitch)
				.rotateY(yaw);
			Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(70.0), 16.0f / 9.0f, 0.05f, 256.0f);
			Matrix4f mvp = new Matrix4f(proj).mul(view);

			Vector3f lightDir = new Vector3f(
				random.nextFloat() * 2.0f - 1.0f,
				0.2f + random.nextFloat() * 0.8f,
				random.nextFloat() * 2.0f - 1.0f
			).normalize();

			BoxCuller voxelCuller = (trial % 2 == 0) ? new BoxCuller(64.0) : null;
			BoxCuller distanceCuller = new BoxCuller(128.0);
			double camX = (random.nextDouble() - 0.5) * 400.0;
			double camY = 64.0 + (random.nextDouble() - 0.5) * 80.0;
			double camZ = (random.nextDouble() - 0.5) * 400.0;

			SafeZoneCullingFrustum safeZone = new SafeZoneCullingFrustum(mvp, shadowProj, lightDir, voxelCuller, distanceCuller);
			safeZone.prepare(camX, camY, camZ);

			AdvancedShadowCullingFrustum advanced = new AdvancedShadowCullingFrustum(mvp, shadowProj, lightDir, null);
			advanced.prepare(camX, camY, camZ);

			int baseChunkX = ((int) Math.floor(camX) >> 4) - 8;
			int baseChunkZ = ((int) Math.floor(camZ) >> 4) - 8;

			for (int cz = 0; cz < 16; cz++) {
				for (int cx = 0; cx < 16; cx++) {
					float minX = (baseChunkX + cx) * 16.0f;
					float minZ = (baseChunkZ + cz) * 16.0f;
					float maxX = minX + 16.0f;
					float maxZ = minZ + 16.0f;

					assertColumnParity(advanced, minX, -64.0f, minZ, maxX, 320.0f, maxZ);
					assertColumnParity(safeZone, minX, -64.0f, minZ, maxX, 320.0f, maxZ);
				}
			}
		}
	}

	private static void assertColumnParity(ShadowFrustum frustum, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		int columnResult = frustum.testColumnVisibility(minX, minY, minZ, maxX, maxY, maxZ);
		AdvancedShadowCullingFrustum aabbFrustum = (AdvancedShadowCullingFrustum) frustum;

		for (int sy = -4; sy < 20; sy++) {
			float sMinY = sy * 16.0f;
			float sMaxY = sMinY + 16.0f;
			boolean boundsVisible = frustum.isVisibleBounds(minX, sMinY, minZ, maxX, sMaxY, maxZ);
			boolean aabbVisible = aabbFrustum.isVisible(new AABB(minX, sMinY, minZ, maxX, sMaxY, maxZ));
			boolean fastVisible = aabbFrustum.fastAabbTest(minX, sMinY, minZ, maxX, sMaxY, maxZ) != 0;
			assertEquals(aabbVisible, boundsVisible, "Bounds vs AABB mismatch");
			assertEquals(aabbVisible, fastVisible, "fastAabbTest vs AABB mismatch");

			if (columnResult == FrustumIntersection.OUTSIDE) {
				assertFalse(boundsVisible, "OUTSIDE column contained visible section");
			} else if (columnResult == FrustumIntersection.INSIDE) {
				assertTrue(boundsVisible, "INSIDE column missed section visibility");
			}
		}
	}

	@Test
	void boxCullerMatchesAabbAndWorldIntersection() {
		BoxCuller culler = new BoxCuller(48.0);
		culler.setPosition(100.0, 64.0, -50.0);

		assertEquals(FrustumIntersection.OUTSIDE, culler.intersectWorldAab(200.0f, 0.0f, 0.0f, 216.0f, 16.0f, 16.0f));
		assertEquals(FrustumIntersection.INSIDE, culler.intersectWorldAab(80.0f, 40.0f, -70.0f, 120.0f, 80.0f, -30.0f));
		assertEquals(FrustumIntersection.INTERSECT, culler.intersectWorldAab(140.0f, 40.0f, -70.0f, 160.0f, 80.0f, -30.0f));

		BoxCullingFrustum boxFrustum = new BoxCullingFrustum(new BoxCuller(48.0));
		boxFrustum.prepare(100.0, 64.0, -50.0);
		assertTrue(boxFrustum.isVisibleBounds(80.0f, 40.0f, -70.0f, 120.0f, 80.0f, -30.0f));
		assertFalse(boxFrustum.isVisibleBounds(200.0f, 0.0f, 0.0f, 216.0f, 16.0f, 16.0f));
	}
}
