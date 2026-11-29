package net.pryzma.shader.mixinterface;

public interface GpuTextureInterface {
	int pryzma$getGlId();
	default void pryzma$markMipmapNonLinear() {}
}
