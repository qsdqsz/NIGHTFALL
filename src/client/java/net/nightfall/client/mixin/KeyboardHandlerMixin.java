package net.nightfall.client.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.nightfall.client.NightfallClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"))
	private void nightfall$onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			client.getKeybindManager().onKeyPress(event.key(), action, event.modifiers());
		}
	}

	@Inject(method = "charTyped", at = @At("HEAD"))
	private void nightfall$onCharTyped(long window, CharacterEvent event, CallbackInfo ci) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			client.getKeybindManager().onCharTyped(event.codepoint());
		}
	}
}
