package net.pryzma.shader.targets.backed;

import com.mojang.blaze3d.platform.NativeImage;
import net.pryzma.shader.gl.ShaderRenderSystem;
import net.pryzma.shader.gl.texture.TextureAccess;
import net.pryzma.shader.gl.texture.TextureType;
import net.pryzma.shader.pbr.TextureTracker;
import net.pryzma.shader.shaderpack.texture.CustomTextureData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL20C;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.IntSupplier;

public class NativeImageBackedCustomTexture extends DynamicTexture implements TextureAccess {
	public NativeImageBackedCustomTexture(CustomTextureData.PngData textureData) throws IOException {
		super(() -> "pryzma_custom_texture", create(textureData.getContent()));
		upload();

		boolean blur = textureData.getFilteringData().shouldBlur();
		boolean clamp = textureData.getFilteringData().shouldClamp();

		int id = getId();
		int filter = blur ? GL11C.GL_LINEAR : GL11C.GL_NEAREST;
		int wrap = clamp ? GL13C.GL_CLAMP_TO_EDGE : GL11C.GL_REPEAT;

		// Celian: Wait, why did unblurred custom LUT PNGs still come out blurry?
		// Ranni: GlDevice allocates every texture with OpenGL's LINEAR mag default. Set both branches explicitly so GL stops guessing.
		ShaderRenderSystem.texParameteri(id, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, filter);
		ShaderRenderSystem.texParameteri(id, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, filter);
		ShaderRenderSystem.texParameteri(id, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_S, wrap);
		ShaderRenderSystem.texParameteri(id, GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_T, wrap);
		ShaderRenderSystem.texParameteri(id, GL11C.GL_TEXTURE_2D, GL20C.GL_TEXTURE_MAX_LEVEL, 0);
	}

	private static NativeImage create(byte[] content) throws IOException {
		ByteBuffer buffer = ByteBuffer.allocateDirect(content.length);
		buffer.put(content);
		buffer.flip();

		return NativeImage.read(buffer);
	}

	public int getId() {
		return TextureTracker.getTextureId(this);
	}

	@Override
	public void upload() {
		super.upload();
	}

	@Override
	public TextureType getType() {
		return TextureType.TEXTURE_2D;
	}

	@Override
	public IntSupplier getTextureId() {
		return this::getId;
	}
}
