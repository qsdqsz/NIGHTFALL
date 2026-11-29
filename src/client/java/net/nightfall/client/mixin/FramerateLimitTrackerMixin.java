package net.nightfall.client.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import net.nightfall.client.NightfallClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "getFramerateLimit()I", at = @At("HEAD"), cancellable = true)
	private void nightfall$optimizeUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null && minecraft != null && !minecraft.isWindowActive()) {
			int cap = client.getSettingsState().unfocusedFpsLimit;
			if (cap > 0 && cap < 260) {
				cir.setReturnValue(cap);
			}
		}
	}
}
