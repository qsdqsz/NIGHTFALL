package net.nightfall.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("rightClickDelay")
	int nightfall$getRightClickDelay();

	@Accessor("rightClickDelay")
	void nightfall$setRightClickDelay(int delay);
}
