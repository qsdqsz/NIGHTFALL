package net.nightfall.client.theme;

import java.util.List;

public final class ThemeManager {
	public record ThemePreset(
		String id,
		String name,
		int background,
		int panel,
		int panelAlt,
		int accent,
		int accentGlow,
		int cyanAccent,
		int border,
		int textPrimary,
		int textMuted
	) {}

	private static final List<ThemePreset> PRESETS = List.of(
		new ThemePreset(
			"nightfall_midnight",
			"Nightfall Midnight",
			0xE80A0912,
			0xF2120E21,
			0xFF1A1430,
			0xFF9D4EDD,
			0x88C77DFF,
			0xFF38BDF8,
			0xFF3B2660,
			0xFFF5F3FF,
			0xFF9F96B8
		),
		new ThemePreset(
			"obsidian_violet",
			"Obsidian Violet",
			0xEC07070B,
			0xF4100D18,
			0xFF171226,
			0xFF7C3AED,
			0x88A78BFA,
			0xFF22D3EE,
			0xFF2D2248,
			0xFFFAFAFF,
			0xFF9CA3AF
		),
		new ThemePreset(
			"amethyst_cyan",
			"Amethyst Cyan",
			0xEB080B14,
			0xF2111629,
			0xFF181F38,
			0xFFA855F7,
			0x88D8B4FE,
			0xFF06B6D4,
			0xFF31345E,
			0xFFF8FAFC,
			0xFF94A3B8
		),
		new ThemePreset(
			"eclipse_crimson",
			"Eclipse Violet",
			0xEC0B070E,
			0xF2170E1F,
			0xFF231330,
			0xFFC026D3,
			0x88E879F9,
			0xFF38BDF8,
			0xFF4A2161,
			0xFFFDF4FF,
			0xFFB8A2C8
		)
	);

	private ThemePreset activeTheme = PRESETS.get(0);
	private float animationSpeed = 1.0f;
	private boolean glowEnabled = true;

	public ThemePreset getBaseTheme() {
		return activeTheme;
	}

	public ThemePreset getActiveTheme() {
		net.nightfall.client.NightfallClient client = net.nightfall.client.NightfallClient.getInstance();
		if (client == null || client.getSettingsState() == null) {
			return activeTheme;
		}
		var cfg = client.getSettingsState();
		int accent = activeTheme.accent();
		if (cfg.rainbowAccent) {
			float hue = (System.currentTimeMillis() % 4500L) / 4500.0f;
			accent = hsvToRgb(hue, 0.72f, 0.96f);
		} else if (cfg.customAccentColor != 0) {
			accent = 0xFF000000 | (cfg.customAccentColor & 0x00FFFFFF);
		}

		int glowAlpha = Math.max(0, Math.min(255, Math.round(136 * Math.max(0f, Math.min(2.0f, cfg.glowIntensity)))));
		int accentGlow = (glowAlpha << 24) | (accent & 0x00FFFFFF);

		int bgAlpha = Math.max(120, Math.min(250, Math.round(255 * Math.max(0.5f, Math.min(1.0f, cfg.panelOpacity)))));
		int panelAlpha = Math.max(135, Math.min(255, bgAlpha + 10));
		int bg = (bgAlpha << 24) | (activeTheme.background() & 0x00FFFFFF);
		int panel = (panelAlpha << 24) | (activeTheme.panel() & 0x00FFFFFF);

		return new ThemePreset(
			activeTheme.id(),
			activeTheme.name(),
			bg,
			panel,
			activeTheme.panelAlt(),
			accent,
			accentGlow,
			activeTheme.cyanAccent(),
			cfg.customAccentColor != 0 || cfg.rainbowAccent ? ((0xAA << 24) | (accent & 0x00FFFFFF)) : activeTheme.border(),
			activeTheme.textPrimary(),
			activeTheme.textMuted()
		);
	}

	private static int hsvToRgb(float h, float s, float v) {
		int i = (int) Math.floor(h * 6f);
		float f = h * 6f - i;
		float p = v * (1f - s);
		float q = v * (1f - f * s);
		float t = v * (1f - (1f - f) * s);
		float r, g, b;
		switch (i % 6) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return (0xFF << 24)
			| (Math.round(r * 255f) << 16)
			| (Math.round(g * 255f) << 8)
			| Math.round(b * 255f);
	}

	public List<ThemePreset> getPresets() {
		return PRESETS;
	}

	public void setThemeById(String id) {
		for (ThemePreset p : PRESETS) {
			if (p.id().equalsIgnoreCase(id) || p.name().equalsIgnoreCase(id)) {
				this.activeTheme = p;
				return;
			}
		}
	}

	public float getAnimationSpeed() {
		return animationSpeed;
	}

	public void setAnimationSpeed(float animationSpeed) {
		this.animationSpeed = Math.max(0.25f, Math.min(2.5f, animationSpeed));
	}

	public boolean isGlowEnabled() {
		return glowEnabled;
	}

	public void setGlowEnabled(boolean glowEnabled) {
		this.glowEnabled = glowEnabled;
	}
}
