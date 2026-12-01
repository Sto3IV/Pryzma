package net.pryzma.shader.pipeline.programs;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;

import java.util.List;

public interface PrProgram {
	void pryzma$setupState(List<BindGroupLayout.UniformDescription> samplers);

	void pryzma$clearState();

	int pryzma$getBlockIndex(int program, CharSequence uniformBlockName);

	boolean pryzma$isSetUp();

	default void pryzma$refreshMatrices() {
	}
}
