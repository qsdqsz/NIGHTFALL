package net.nightfall.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

public class KeybindSetting extends Setting<Integer> {
	public KeybindSetting(String name, String description, int defaultKey) {
		super(name, description, defaultKey);
	}

	public String getKeyName() {
		int key = get();
		if (key <= 0) return "NONE";
		if (key == InputConstants.KEY_RSHIFT) return "RSHIFT";
		if (key == InputConstants.KEY_LSHIFT) return "LSHIFT";
		if (key == InputConstants.KEY_RCONTROL) return "RCTRL";
		if (key == InputConstants.KEY_LCONTROL) return "LCTRL";
		if (key == InputConstants.KEY_MULTIPLY) return "NUM *";
		if (key == InputConstants.KEY_GRAVE) return "`";
		if (key == InputConstants.KEY_SPACE) return "SPACE";
		if (key == InputConstants.KEY_TAB) return "TAB";
		if (key == InputConstants.KEY_ESCAPE) return "ESC";
		if (key == InputConstants.KEY_LALT) return "LALT";
		if (key == InputConstants.KEY_RALT) return "RALT";
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString().toUpperCase();
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsInt());
		}
	}
}
