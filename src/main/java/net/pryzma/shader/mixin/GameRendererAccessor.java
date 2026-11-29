package net.pryzma.shader.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
	@Invoker("shouldRenderBlockOutline")
	boolean shouldRenderBlockOutlineA();

	@Invoker
	void invokeBobView(CameraRenderState state, PoseStack target);

	@Invoker
	void invokeBobHurt(CameraRenderState state, PoseStack target);
}
