package net.nightfall.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.nightfall.client.NightfallClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void nightfall$onSetupFog(Camera camera, int renderDistance, DeltaTracker delta, float darken, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		var fogMod = client.getModuleManager().getByName("Fog");
		if (fogMod != null && fogMod.isEnabled()) {
			FogData data = cir.getReturnValue();
			if (data != null) {
				data.environmentalStart = 10000.0f;
				data.environmentalEnd = 10000.0f;
				data.renderDistanceStart = 10000.0f;
				data.renderDistanceEnd = 10000.0f;
			}
		}
	}
}
