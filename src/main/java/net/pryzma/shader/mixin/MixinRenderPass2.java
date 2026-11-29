package net.pryzma.shader.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import net.pryzma.shader.mixinterface.RenderPassInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderPass.class)
public interface MixinRenderPass2 extends RenderPassInterface {
}
