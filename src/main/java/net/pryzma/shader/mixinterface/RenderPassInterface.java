package net.pryzma.shader.mixinterface;

public interface RenderPassInterface {
	default void pryzma$setCustomPass(CustomPass pass) {
		throw new UnsupportedOperationException();
	}

	default CustomPass pryzma$getCustomPass() {
		throw new UnsupportedOperationException();
	}

	default void pryzma$skipNullUniforms() {
	}
}
