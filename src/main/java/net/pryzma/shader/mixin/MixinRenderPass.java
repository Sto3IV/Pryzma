package net.pryzma.shader.mixin;

import com.mojang.renderpearl.backend.opengl.GlRenderPass;
import it.unimi.dsi.fastutil.booleans.BooleanList;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import net.pryzma.shader.mixinterface.CustomPass;
import net.pryzma.shader.mixinterface.RenderPassInterface;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GlRenderPass.class)
public class MixinRenderPass implements RenderPassInterface {
	@Shadow
	@Final
	protected ReferenceList<Object> uniforms;
	@Shadow
	@Final
	protected BooleanList dirtyUniforms;

	@Unique
	private CustomPass pryzma$customPass;

	@Override
	public void pryzma$setCustomPass(CustomPass pass) {
		this.pryzma$customPass = pass;
	}

	@Override
	public CustomPass pryzma$getCustomPass() {
		return this.pryzma$customPass;
	}

	// Ranni: Null uniforms left inside RenderPearl's dirtyUniforms bitset blow up on draw. Clearing the dirty flag instead of arguing with it.
	@Override
	public void pryzma$skipNullUniforms() {
		int count = Math.min(this.uniforms.size(), this.dirtyUniforms.size());
		for (int i = 0; i < count; i++) {
			if (this.uniforms.get(i) == null) {
				this.dirtyUniforms.set(i, false);
			}
		}
	}
}
