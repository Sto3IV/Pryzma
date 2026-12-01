package net.pryzma.shader.pathways;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.pryzma.shader.gl.ShaderRenderSystem;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Renders a full-screen textured quad to the screen. Used in composite / deferred rendering.
 */
public class FullScreenQuadRenderer {
	public static final FullScreenQuadRenderer INSTANCE = new FullScreenQuadRenderer();

	private int vao = -1;
	private int vbo = -1;

	private FullScreenQuadRenderer() {
	}

	private void ensureInitialized() {
		if (vao != -1) {
			return;
		}

		vao = GL30C.glGenVertexArrays();
		vbo = GL15C.glGenBuffers();

		GL30C.glBindVertexArray(vao);
		GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo);

		// Single oversized clipped triangle covers [0,1]x[0,1] without diagonal quad helper overshading.
		float[] vertices = {
			0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
			2.0F, 0.0F, 0.0F, 2.0F, 0.0F,
			0.0F, 2.0F, 0.0F, 0.0F, 2.0F
		};

		FloatBuffer buffer = MemoryUtil.memAllocFloat(vertices.length);
		buffer.put(vertices).flip();
		GL15C.glBufferData(GL15C.GL_ARRAY_BUFFER, buffer, GL15C.GL_STATIC_DRAW);
		MemoryUtil.memFree(buffer);

		// Position: attribute 0, 3 floats
		GL20C.glEnableVertexAttribArray(0);
		GL20C.glVertexAttribPointer(0, 3, GL11C.GL_FLOAT, false, 5 * Float.BYTES, 0);

		// UV: attribute 1, 2 floats
		GL20C.glEnableVertexAttribArray(1);
		GL20C.glVertexAttribPointer(1, 2, GL11C.GL_FLOAT, false, 5 * Float.BYTES, 3 * Float.BYTES);

		GL30C.glBindVertexArray(0);
		GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, 0);
	}

	public void render() {
		begin();
		renderQuad();
		end();
	}

	public void begin() {
		ensureInitialized();
		GlStateManager._disableDepthTest();
		GlStateManager._glBindVertexArray(vao);
	}

	public void renderQuad() {
		ShaderRenderSystem.overridePolygonMode();
		GL11C.glDrawArrays(GL11C.GL_TRIANGLES, 0, 3);
		ShaderRenderSystem.restorePolygonMode();
	}

	public void end() {
		GlStateManager._glBindVertexArray(0);
		GlStateManager._enableDepthTest();
	}
}
