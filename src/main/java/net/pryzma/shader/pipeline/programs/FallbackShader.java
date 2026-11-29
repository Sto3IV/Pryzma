package net.pryzma.shader.pipeline.programs;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.pryzma.shader.compat.SkipList;
import net.pryzma.shader.gl.blending.BlendModeOverride;
import net.pryzma.shader.gl.blending.DepthColorStorage;
import net.pryzma.shader.gl.framebuffer.GlFramebuffer;
import net.pryzma.shader.mixinterface.ShaderInstanceInterface;
import net.pryzma.shader.pipeline.ShadedWorldRenderingPipeline;
import net.pryzma.shader.uniforms.CapturedRenderingState;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL46C;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FallbackShader extends GlProgram implements PrProgram {
	private final ShadedWorldRenderingPipeline parent;
	private final BlendModeOverride blendModeOverride;
	private final GlFramebuffer writingToBeforeTranslucent;
	private final GlFramebuffer writingToAfterTranslucent;

	private final int FOG_DENSITY;
	private final int FOG_IS_EXP2;
	private final int gtexture;
	private final int overlay;
	private final int lightmap;
	private boolean isSetUp;

	public FallbackShader(int programId, RenderPipeline pipeline, String string, VertexFormat vertexFormat,
						  GlFramebuffer writingToBeforeTranslucent, GlFramebuffer writingToAfterTranslucent,
						  BlendModeOverride blendModeOverride, float alphaValue, ShadedWorldRenderingPipeline parent) throws IOException {
		super(programId, string);
		if (this instanceof ShaderInstanceInterface si) {
			si.setShouldSkip(SkipList.NONE);
		}

		super.setupBindGroupLayouts(PrBindings.canonicalUniforms());

		this.parent = parent;
		this.blendModeOverride = blendModeOverride;
		this.writingToBeforeTranslucent = writingToBeforeTranslucent;
		this.writingToAfterTranslucent = writingToAfterTranslucent;

		this.FOG_DENSITY = GlStateManager._glGetUniformLocation(programId, "FogDensity");
		this.FOG_IS_EXP2 = GlStateManager._glGetUniformLocation(programId, "FogIsExp2");

		this.gtexture = GlStateManager._glGetUniformLocation(programId, "gtexture");
		this.overlay = GlStateManager._glGetUniformLocation(programId, "overlay");
		this.lightmap = GlStateManager._glGetUniformLocation(programId, "lightmap");

		GlStateManager._glUseProgram(programId);

		int ALPHA_TEST_VALUE = GlStateManager._glGetUniformLocation(programId, "AlphaTestValue");

		if (ALPHA_TEST_VALUE > -1) {
			GL46C.glUniform1f(ALPHA_TEST_VALUE, alphaValue);
		}
	}

	@Override
	public void pryzma$clearState() {
		if (this.blendModeOverride != null) {
			BlendModeOverride.restore();
		}

		isSetUp = false;
	}

	@Override
	public int pryzma$getBlockIndex(int program, CharSequence uniformBlockName) {
		return GL31C.glGetUniformBlockIndex(program, uniformBlockName);
	}

	@Override
	public boolean pryzma$isSetUp() {
		return isSetUp;
	}

	@Override
	public void pryzma$setupState(List<BindGroupLayout.UniformDescription> samplers) {
		isSetUp = true;
		DepthColorStorage.unlockDepthColor();

		GlStateManager._glUseProgram(getProgramId());

		if (FOG_DENSITY > -1 && FOG_IS_EXP2 > -1) {
			float fogDensity = CapturedRenderingState.INSTANCE.getFogDensity();

			if (fogDensity >= 0.0) {
				GL46C.glUniform1f(FOG_DENSITY, fogDensity);
				GL46C.glUniform1i(FOG_IS_EXP2, 1);
			} else {
				GL46C.glUniform1f(FOG_DENSITY, 0.0f);
				GL46C.glUniform1i(FOG_IS_EXP2, 0);
			}
		}

		GlStateManager._glUniform1i(gtexture, 0);
		GlStateManager._glUniform1i(overlay, 1);
		GlStateManager._glUniform1i(lightmap, 2);

		if (this.blendModeOverride != null) {
			this.blendModeOverride.apply();
		}

		if (parent.isBeforeTranslucent) {
			writingToBeforeTranslucent.bind();
		} else {
			writingToAfterTranslucent.bind();
		}
	}
}
