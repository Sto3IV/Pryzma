package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.common.BaseGpuTexture;
import net.pryzma.shader.mixinterface.GpuTextureInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BaseGpuTexture.class)
public abstract class MixinGpuTexture2 implements GpuTextureInterface {
	@Override
	public int pryzma$getGlId() {
		throw new AssertionError("Why.");
	}

	@Override
	public void pryzma$markMipmapNonLinear() {
		throw new AssertionError("Why.");
	}
}
