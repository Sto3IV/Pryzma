package net.pryzma.shader.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.pryzma.shader.gl.GlStateManagerAccessor;
import net.pryzma.shader.gl.blending.BlendModeStorage;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = GlStateManager.class, remap = false)
public class MixinGlStateManager_BlendOverride {
	@WrapMethod(method = "_disableBlend(I)V")
	private static void pryzma$blendDisableLock(int index, Operation<Void> original) {
		if (BlendModeStorage.isBlendLocked()) {
			BlendModeStorage.deferBlendModeToggle(index, false);
			return;
		}
		original.call(index);
	}

	@WrapMethod(method = "_enableBlend(I)V")
	private static void pryzma$blendEnableLock(int index, Operation<Void> original) {
		if (BlendModeStorage.isBlendLocked()) {
			BlendModeStorage.deferBlendModeToggle(index, true);
			return;
		}
		original.call(index);
	}

	@WrapMethod(method = "_blendFuncSeparate(IIII)V")
	private static void pryzma$blendFuncSeparateLock(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha, Operation<Void> original) {
		if (BlendModeStorage.isBlendLocked()) {
			BlendModeStorage.deferBlendFunc(srcRgb, dstRgb, srcAlpha, dstAlpha);
			return;
		}
		if (BlendModeStorage.isBlendUnknown()) {
			GlStateManager.BlendState blend = GlStateManagerAccessor.getBLEND();
			blend.srcRgb = srcRgb;
			blend.dstRgb = dstRgb;
			blend.srcAlpha = srcAlpha;
			blend.dstAlpha = dstAlpha;
			GlStateManager.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
			return;
		}
		original.call(srcRgb, dstRgb, srcAlpha, dstAlpha);
	}
}
