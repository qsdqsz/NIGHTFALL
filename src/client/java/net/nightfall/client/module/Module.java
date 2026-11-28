package net.nightfall.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.setting.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public abstract class Module {
	protected final Minecraft mc = Minecraft.getInstance();

	private final String name;
	private final String description;
	private final Category category;
	private final ModuleStatus status;
	private final String statusNote;

	private boolean enabled;
	private boolean drawn = true;
	private final List<Setting<?>> settings = new ArrayList<>();
	private final KeybindSetting keybind;

	protected Module(String name, String description, Category category) {
		this(name, description, category, ModuleStatus.IMPLEMENTED, "Client-side module ready.");
	}

	protected Module(String name, String description, Category category, ModuleStatus status, String statusNote) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.status = status;
		this.statusNote = statusNote;
		this.keybind = addSetting(new KeybindSetting("Keybind", "Toggle keybind for " + name, 0));
	}

	protected <S extends Setting<?>> S addSetting(S setting) {
		settings.add(setting);
		return setting;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public ModuleStatus getStatus() {
		return status;
	}

	public String getStatusNote() {
		return statusNote;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean isDrawn() {
		return drawn;
	}

	public void setDrawn(boolean drawn) {
		this.drawn = drawn;
	}

	public int getKeyCode() {
		return keybind.get();
	}

	public void setKeyCode(int keyCode) {
		keybind.set(keyCode);
	}

	public KeybindSetting getKeybindSetting() {
		return keybind;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public String getHudTag() {
		return "";
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void setEnabled(boolean next) {
		if (this.enabled == next) return;
		this.enabled = next;
		if (next) {
			onEnable();
			if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getNotifications() != null) {
				NightfallClient.getInstance().getNotifications().push(name, "Enabled", true);
			}
		} else {
			onDisable();
			if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getEventBus() != null) {
				NightfallClient.getInstance().getEventBus().unsubscribeOwner(this);
			}
			if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getNotifications() != null) {
				NightfallClient.getInstance().getNotifications().push(name, "Disabled", false);
			}
		}
	}

	public void forceEnableSilent() {
		if (this.enabled) return;
		this.enabled = true;
		onEnable();
	}

	public void forceDisableSilent() {
		if (!this.enabled) return;
		this.enabled = false;
		onDisable();
		if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getEventBus() != null) {
			NightfallClient.getInstance().getEventBus().unsubscribeOwner(this);
		}
	}

	protected void onEnable() {}

	protected void onDisable() {}

	public void onTick() {}

	public JsonObject toJson() {
		JsonObject obj = new JsonObject();
		obj.addProperty("enabled", enabled);
		obj.addProperty("drawn", drawn);
		JsonObject settingsObj = new JsonObject();
		for (Setting<?> s : settings) {
			settingsObj.add(s.getName(), s.toJson());
		}
		obj.add("settings", settingsObj);
		return obj;
	}

	public void fromJson(JsonObject obj) {
		if (obj == null) return;
		if (obj.has("drawn")) {
			setDrawn(obj.get("drawn").getAsBoolean());
		}
		if (obj.has("settings") && obj.get("settings").isJsonObject()) {
			JsonObject settingsObj = obj.getAsJsonObject("settings");
			for (Map.Entry<String, JsonElement> entry : settingsObj.entrySet()) {
				for (Setting<?> s : settings) {
					if (s.getName().equals(entry.getKey())) {
						s.fromJson(entry.getValue());
					}
				}
			}
		}
		if (obj.has("enabled")) {
			boolean target = obj.get("enabled").getAsBoolean();
			if (target != this.enabled) {
				this.enabled = target;
				if (target) {
					onEnable();
				} else {
					onDisable();
				}
			}
		}
	}
}
