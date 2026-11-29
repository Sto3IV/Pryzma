package net.pryzma.shader.mixinterface;

public interface RenderTargetInterface {
	default void pryzma$bindFramebuffer() {
		throw new AssertionError("Impossible to access.");
	}
}
