package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.api.RenderPassBackend;
import net.pryzma.shader.mixinterface.CustomPass;
import net.pryzma.shader.mixinterface.RenderPassInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderPassBackend.class)
public interface MixinRenderPass_Stub extends RenderPassInterface {
	@Override
	default void pryzma$setCustomPass(CustomPass pass) {
		throw new UnsupportedOperationException();
	}

	@Override
	default CustomPass pryzma$getCustomPass() {
		throw new UnsupportedOperationException();
	}
}
