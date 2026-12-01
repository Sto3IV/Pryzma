package net.pryzma.shader.mixin.shadows;

import net.minecraft.client.RotatingSectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RotatingSectionStorage.class)
public interface RotatingSectionStorageAccessor {
	@Accessor("sectionGridSizeXZ")
	int pryzma$getSectionGridSizeXZ();

	@Accessor("sectionGridSizeY")
	int pryzma$getSectionGridSizeY();
}
