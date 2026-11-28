package net.nightfall.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.List;

public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String name, String description, String defaultValue, String... modes) {
		super(name, description, defaultValue);
		this.modes = Arrays.asList(modes);
	}

	public List<String> getModes() {
		return modes;
	}

	public void cycle() {
		if (modes.isEmpty()) return;
		int idx = modes.indexOf(get());
		int next = (idx + 1) % modes.size();
		set(modes.get(next));
	}

	public void cyclePrev() {
		if (modes.isEmpty()) return;
		int idx = modes.indexOf(get());
		int prev = (idx - 1 + modes.size()) % modes.size();
		set(modes.get(prev));
	}

	@Override
	public void set(String value) {
		if (modes.contains(value)) {
			super.set(value);
		}
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			set(element.getAsString());
		}
	}
}
