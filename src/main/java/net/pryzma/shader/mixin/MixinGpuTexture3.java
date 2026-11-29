package net.pryzma.shader.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import net.pryzma.shader.mixinterface.GpuTextureInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GpuTexture.class)
public interface MixinGpuTexture3 extends GpuTextureInterface {
}
