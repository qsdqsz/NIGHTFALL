package net.nightfall.client.mixin;

import net.minecraft.client.Camera;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.render.RenderModules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
	@Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
	private void nightfall$cameraClip(float startingDistance, CallbackInfoReturnable<Float> cir) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			var mod = client.getModuleManager().getByName("Camera Clip");
			if (mod != null && mod.isEnabled()) {
				float dist = RenderModules.CameraClip.getDistance();
				cir.setReturnValue(dist > 0 ? dist : startingDistance);
			}
		}
	}

	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void nightfall$zoomFov(CallbackInfoReturnable<Float> cir) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			var mod = client.getModuleManager().getByName("Zoom");
			if (mod instanceof RenderModules.Zoom zoom && zoom.isEnabled()) {
				cir.setReturnValue(cir.getReturnValue() / zoom.getZoomFactor());
			}
		}
	}
}
