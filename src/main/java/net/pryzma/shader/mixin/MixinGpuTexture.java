package net.pryzma.shader.mixin;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.backend.common.BaseGpuTexture;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import net.pryzma.shader.mixinterface.GpuTextureInterface;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GlTexture.class)
public abstract class MixinGpuTexture extends BaseGpuTexture implements GpuTextureInterface {
	@Unique
	private boolean mipmapNonLinear;

	public MixinGpuTexture(@Usage int usage, String label, GpuFormat format, int width, int height, int depthOrLayers, int mipLevels) {
		super(usage, label, format, width, height, depthOrLayers, mipLevels);
	}

	@Shadow
	public abstract int glId();

	@Shadow
	@Final
	protected int id;

	@Override
	public int pryzma$getGlId() {
		return this.glId();
	}

	@Override
	public void pryzma$markMipmapNonLinear() {
		this.mipmapNonLinear = true;
	}
}
