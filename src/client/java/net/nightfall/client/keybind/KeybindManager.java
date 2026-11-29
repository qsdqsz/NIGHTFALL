package net.nightfall.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.Module;

public final class KeybindManager {
	private int clickGuiKey = InputConstants.KEY_RSHIFT;
	private int settingsKey = InputConstants.KEY_MULTIPLY;
	private boolean listenAsteriskChar = true;
	private int musicPlayerKey = InputConstants.KEY_M;

	public int getClickGuiKey() {
		return clickGuiKey;
	}

	public void setClickGuiKey(int clickGuiKey) {
		this.clickGuiKey = clickGuiKey;
	}

	public int getSettingsKey() {
		return settingsKey;
	}

	public void setSettingsKey(int settingsKey) {
		this.settingsKey = settingsKey;
	}

	public boolean isListenAsteriskChar() {
		return listenAsteriskChar;
	}

	public void setListenAsteriskChar(boolean listenAsteriskChar) {
		this.listenAsteriskChar = listenAsteriskChar;
	}

	public int getMusicPlayerKey() {
		return musicPlayerKey;
	}

	public void setMusicPlayerKey(int musicPlayerKey) {
		this.musicPlayerKey = musicPlayerKey;
	}

	public void onKeyPress(int keyCode, int action, int modifiers) {
		if (action != InputConstants.PRESS || keyCode <= 0) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gui == null || mc.gui.screen() != null) return;

		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;

		if (keyCode == clickGuiKey) {
			client.openClickGui();
			return;
		}
		if (keyCode == settingsKey) {
			client.openSettingsScreen();
			return;
		}
		if (keyCode == musicPlayerKey) {
			client.openMusicPlayer();
			return;
		}

		mc.execute(() -> {
			for (Module m : client.getModuleManager().getModules()) {
				if (m.getKeyCode() == keyCode) {
					m.toggle();
				}
			}
		});
	}

	public void onCharTyped(int codepoint) {
		if (!listenAsteriskChar || codepoint != '*') return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gui == null || mc.gui.screen() != null) return;
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			client.openSettingsScreen();
		}
	}

	public static String formatKeyName(int key) {
		if (key <= 0) return "NONE";
		if (key == InputConstants.KEY_RSHIFT) return "RSHIFT";
		if (key == InputConstants.KEY_LSHIFT) return "LSHIFT";
		if (key == InputConstants.KEY_MULTIPLY) return "NUM *";
		if (key == InputConstants.KEY_M) return "M";
		if (key == InputConstants.KEY_F8) return "F8";
		if (key == InputConstants.KEY_GRAVE) return "`";
		if (key == InputConstants.KEY_BACKSLASH) return "\\";
		if (key == InputConstants.KEY_RBRACKET) return "]";
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString().toUpperCase();
	}
}
