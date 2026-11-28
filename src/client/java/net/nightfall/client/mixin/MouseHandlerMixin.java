package net.nightfall.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.nightfall.client.NightfallClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onButton", at = @At("HEAD"))
	private void nightfall$onMouseButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null && action == InputConstants.PRESS) {
			client.recordClick(info.button());
		}
	}
}
