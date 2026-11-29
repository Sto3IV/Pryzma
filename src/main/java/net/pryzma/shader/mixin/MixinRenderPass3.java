package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import net.pryzma.shader.mixinterface.CustomPass;
import net.pryzma.shader.mixinterface.RenderPassInterface;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FrontendRenderPass.class)
public class MixinRenderPass3 implements RenderPassInterface {
	@Shadow
	@Final
	private RenderPassBackend backend;

	@Override
	public CustomPass pryzma$getCustomPass() {
		return ((RenderPassInterface) this.backend).pryzma$getCustomPass();
	}

	@Override
	public void pryzma$setCustomPass(CustomPass pass) {
		((RenderPassInterface) this.backend).pryzma$setCustomPass(pass);
	}
}
