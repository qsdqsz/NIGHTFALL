package net.nightfall.client.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FishingHook.class)
public interface FishingHookAccessor {
	@Accessor("biting")
	boolean nightfall$isBiting();

	@Accessor("nibble")
	int nightfall$getNibble();
}
