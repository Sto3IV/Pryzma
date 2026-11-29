package net.pryzma.shader.pipeline.programs;

import com.mojang.renderpearl.backend.opengl.GlProgram;

import java.util.function.Supplier;

public record ShaderSupplier(ShaderKey key, PartialShader id, Supplier<GlProgram> shader) {
}
