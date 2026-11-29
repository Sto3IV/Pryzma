package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.opengl.GlProgram;
import net.pryzma.shader.PryzmaShaders;
import net.pryzma.shader.mixinterface.ShaderInstanceInterface;
import net.pryzma.shader.pipeline.ShaderRenderingPipeline;
import net.pryzma.shader.pipeline.WorldRenderingPipeline;
import net.pryzma.shader.pipeline.programs.ExtendedShader;
import net.pryzma.shader.pipeline.programs.FallbackShader;
import net.pryzma.shader.pipeline.programs.PrProgram;
import net.pryzma.shader.shadows.ShadowRenderer;
import org.lwjgl.opengl.GL31C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.invoke.MethodHandle;

import static net.pryzma.shader.compat.SkipList.ALWAYS;
import static net.pryzma.shader.compat.SkipList.NONE;
import static net.pryzma.shader.compat.SkipList.shouldSkipList;

@Mixin(GlProgram.class)
public abstract class MixinCompiledShaderProgram implements ShaderInstanceInterface {
	@Unique
	private MethodHandle shouldSkip;

	static {
		shouldSkipList.put(ExtendedShader.class, NONE);
		shouldSkipList.put(FallbackShader.class, NONE);
	}

	@Override
	public void setShouldSkip(MethodHandle s) {
		shouldSkip = s;
	}

	public boolean pryzma$shouldSkipThis() {
		if (PryzmaShaders.getShaderConfig().shouldAllowUnknownShaders()) {
			if (ShadowRenderer.ACTIVE) return true;

			if (!shouldOverrideShaders()) return false;

			if (shouldSkip == NONE) return false;
			if (shouldSkip == ALWAYS) return true;

			try {
				return (boolean) shouldSkip.invoke(((GlProgram) (Object) this));
			} catch (Throwable e) {
				throw new RuntimeException(e);
			}
		} else {
			return !(((Object) this) instanceof ExtendedShader || ((Object) this) instanceof FallbackShader || !shouldOverrideShaders());
		}
	}

	@Unique
	private static boolean shouldOverrideShaders() {
		WorldRenderingPipeline pipeline = PryzmaShaders.getPipelineManager().getPipelineNullable();

		if (pipeline instanceof ShaderRenderingPipeline) {
			return ((ShaderRenderingPipeline) pipeline).shouldOverrideShaders();
		} else {
			return false;
		}
	}

	@Redirect(method = "setupBindGroupLayouts", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glGetUniformBlockIndex(ILjava/lang/CharSequence;)I"))
	private int pryzma$changeIndex(int program, CharSequence uniformBlockName) {
		if (this instanceof PrProgram ps) {
			return ps.pryzma$getBlockIndex(program, uniformBlockName);
		} else {
			return GL31C.glGetUniformBlockIndex(program, uniformBlockName);
		}
	}
}
