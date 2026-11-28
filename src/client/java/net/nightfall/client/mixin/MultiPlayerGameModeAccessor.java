package net.nightfall.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
	@Accessor("destroyDelay")
	int nightfall$getDestroyDelay();

	@Accessor("destroyDelay")
	void nightfall$setDestroyDelay(int delay);
}
