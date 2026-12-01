package net.pryzma.shader.mixin;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.Uniform;
import net.pryzma.shader.mixinterface.GlProgramBindings;
import net.pryzma.shader.pipeline.programs.PrBindings;
import net.pryzma.shader.pipeline.programs.PrProgram;
import org.lwjgl.opengl.GL31C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Mixin(GlProgram.class)
public class MixinGlProgram implements GlProgramBindings {
	@Shadow
	@Final
	private List<Uniform> uniforms;
	@Shadow
	@Final
	private int programId;
	@Shadow
	private Uniform.Ubo pushConstant;

	@Unique
	private final Map<String, Uniform.Utb> pryzma$textureBuffers = new HashMap<>();
	@Unique
	private List<BindGroupLayout.UniformDescription> pryzma$lastUniformDescriptions;
	@Unique
	private int pryzma$lastPushConstantsSize = -1;

	@Inject(method = "setupBindGroupLayouts", at = @At("HEAD"), cancellable = true)
	private void pryzma$setupInitialBindings(List<BindGroupLayout.UniformDescription> descriptions, CallbackInfo ci) {
		if ((Object) this instanceof PrProgram) {
			pryzma$setupBindings(descriptions, 0);
			ci.cancel();
		}
	}

	@Override
	public void pryzma$setupBindings(List<BindGroupLayout.UniformDescription> descriptions, int pushConstantsSize) {
		if (this.pryzma$lastUniformDescriptions == descriptions && this.pryzma$lastPushConstantsSize == pushConstantsSize) {
			return;
		}
		this.pryzma$lastUniformDescriptions = descriptions;
		this.pryzma$lastPushConstantsSize = pushConstantsSize;

		this.pushConstant = pushConstantsSize > 0 ? new Uniform.Ubo(PrBindings.PUSH_CONSTANTS) : null;

		while (this.uniforms.size() < Math.max(descriptions.size(), PrBindings.RESOURCE_COUNT)) {
			this.uniforms.add(null);
		}

		for (int i = 0; i < this.uniforms.size(); i++) {
			this.uniforms.set(i, null);
		}

		for (int i = 0; i < descriptions.size(); i++) {
			this.uniforms.set(i, pryzma$createBinding(descriptions.get(i)));
		}
	}

	@Inject(method = "close", at = @At("HEAD"))
	private void pryzma$deleteTextureBuffers(CallbackInfo ci) {
		this.pryzma$lastUniformDescriptions = null;
		this.pryzma$lastPushConstantsSize = -1;
		if (this.pryzma$textureBuffers.isEmpty()) {
			return;
		}

		for (int i = 0; i < this.uniforms.size(); i++) {
			if (this.uniforms.get(i) instanceof Uniform.Utb) {
				this.uniforms.set(i, null);
			}
		}

		this.pryzma$textureBuffers.values().forEach(Uniform.Utb::close);
		this.pryzma$textureBuffers.clear();
	}

	@Unique
	private Uniform pryzma$createBinding(BindGroupLayout.UniformDescription description) {
		return switch (description.type()) {
			case UNIFORM_BUFFER -> {
				int binding = pryzma$uniformBufferBinding(description.name());
				if (binding < 0 || !pryzma$hasUniformBlock(description.name())) {
					yield null;
				}
				yield new Uniform.Ubo(binding);
			}
			case COMBINED_IMAGE_SAMPLER -> {
				int binding = pryzma$samplerBinding(description.name());
				yield binding < 0 ? null : new Uniform.Sampler(binding);
			}
			case TEXEL_BUFFER -> {
				int binding = pryzma$samplerBinding(description.name());
				yield binding < 0 ? null : this.pryzma$textureBuffers.computeIfAbsent(description.name(), name -> new Uniform.Utb(binding, Objects.requireNonNull(description.gpuFormat())));
			}
		};
	}

	@Unique
	private boolean pryzma$hasUniformBlock(String name) {
		// Multiple layouts (e.g. DynamicTransforms and TerrainUniform) share OpenGL UBO binding 0,
		// so only bind blocks actually declared by this linked GL program.
		return switch (name) {
			case "DynamicTransforms" -> pryzma$hasAnyBlock("iris_DynamicTransforms", "DynamicTransforms");
			case "TerrainUniform" -> pryzma$hasAnyBlock("iris_TerrainUniform", "TerrainUniform");
			case "ChunkSection" -> pryzma$hasAnyBlock("iris_ChunkSection", "ChunkSection");
			case "CloudInfo" -> pryzma$hasAnyBlock("iris_CloudInfo", "CloudInfo");
			case "Projection" -> pryzma$hasAnyBlock("iris_Projection", "Projection");
			case "Globals" -> pryzma$hasAnyBlock("iris_Globals", "Globals");
			case "Fog" -> pryzma$hasAnyBlock("iris_Fog", "Fog");
			case "Lighting" -> pryzma$hasAnyBlock("iris_Lighting", "Lighting");
			case "u_Globals" -> pryzma$hasAnyBlock("u_Globals");
			default -> true;
		};
	}

	@Unique
	private boolean pryzma$hasAnyBlock(String... names) {
		for (String blockName : names) {
			if (GL31C.glGetUniformBlockIndex(this.programId, blockName) != GL31C.GL_INVALID_INDEX) {
				return true;
			}
		}
		return false;
	}

	@Unique
	private static int pryzma$uniformBufferBinding(String name) {
		return switch (name) {
			case "DynamicTransforms", "TerrainUniform" -> PrBindings.DYNAMIC_TRANSFORMS;
			case "ChunkSection" -> PrBindings.CHUNK_SECTION;
			case "CloudInfo" -> PrBindings.CLOUD_INFO;
			case "Projection" -> PrBindings.PROJECTION;
			case "Globals" -> PrBindings.GLOBALS;
			case "Fog" -> PrBindings.FOG;
			case "Lighting" -> PrBindings.LIGHTING;
			case "u_Globals" -> PrBindings.SODIUM_GLOBALS;
			default -> -1;
		};
	}

	@Unique
	private static int pryzma$samplerBinding(String name) {
		return switch (name) {
			case "Sampler0", "u_BlockTex" -> PrBindings.ALBEDO_TEXTURE;
			case "Sampler1" -> PrBindings.OVERLAY_TEXTURE;
			case "Sampler2", "u_LightTex" -> PrBindings.LIGHTMAP_TEXTURE;
			case "CloudFaces", "u_SectionTimeInfo" -> PrBindings.AUX_TEXTURE;
			default -> -1;
		};
	}
}
