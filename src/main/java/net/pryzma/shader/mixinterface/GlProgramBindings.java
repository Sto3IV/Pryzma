package net.pryzma.shader.mixinterface;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;

import java.util.List;

public interface GlProgramBindings {
	void pryzma$setupBindings(List<BindGroupLayout.UniformDescription> descriptions, int pushConstantsSize);
}
