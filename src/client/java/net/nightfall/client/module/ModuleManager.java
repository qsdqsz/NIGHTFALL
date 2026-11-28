package net.nightfall.client.module;

import net.nightfall.client.NightfallClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();

	public void register(Module module) {
		modules.add(module);
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public List<Module> getByCategory(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.getCategory() == category) {
				out.add(m);
			}
		}
		return out;
	}

	public List<Module> search(String query) {
		if (query == null || query.isBlank()) return getModules();
		String q = query.trim().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.getName().toLowerCase(Locale.ROOT).contains(q)
				|| m.getDescription().toLowerCase(Locale.ROOT).contains(q)
				|| m.getCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(m);
			}
		}
		return out;
	}

	public List<Module> getEnabledModules() {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.isEnabled()) {
				out.add(m);
			}
		}
		return out;
	}

	public Module getByName(String name) {
		if (name == null) return null;
		for (Module m : modules) {
			if (m.getName().equalsIgnoreCase(name.trim())) {
				return m;
			}
		}
		return null;
	}

	public void onTick() {
		for (Module m : modules) {
			if (m.isEnabled()) {
				try {
					m.onTick();
				} catch (Exception e) {
					NightfallClient.logError("Tick error in module " + m.getName(), e);
				}
			}
		}
	}

	public void disableAllNonHud() {
		for (Module m : modules) {
			if (m.getCategory() != Category.HUD && m.isEnabled()) {
				m.forceDisableSilent();
			}
		}
	}

	public void disableAll() {
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.forceDisableSilent();
			}
		}
	}
}
