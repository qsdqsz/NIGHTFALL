package net.nightfall.client.mixin;

import net.minecraft.client.Minecraft;
import net.nightfall.client.NightfallClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Inject(at = @At("HEAD"), method = "run")
	private void nightfall$onRun(CallbackInfo info) {
		// NIGHTFALL Mixin active
	}

	@Inject(at = @At("HEAD"), method = "getFramerateLimit", cancellable = true)
	private void nightfall$optimizeUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
		Minecraft self = (Minecraft) (Object) this;
		NightfallClient client = NightfallClient.getInstance();
		if (client != null && !self.isWindowActive()) {
			int cap = client.getSettingsState().unfocusedFpsLimit;
			if (cap > 0 && cap < 260) {
				cir.setReturnValue(cap);
			}
		}
	}

	@Inject(at = @At("HEAD"), method = "shouldEntityAppearGlowing", cancellable = true)
	private void nightfall$chamsGlow(net.minecraft.world.entity.Entity entity, CallbackInfoReturnable<Boolean> cir) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			var chams = client.getModuleManager().getByName("Chams");
			if (chams != null && chams.isEnabled()) {
				cir.setReturnValue(true);
			}
		}
	}
}
