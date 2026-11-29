package net.nightfall.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.keybind.KeybindManager;
import net.nightfall.client.module.Module;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;

import java.util.ArrayList;
import java.util.List;

public class NightfallSettingsScreen extends Screen {
	private enum Section {
		GENERAL("General"),
		CUSTOMIZATION("Customization"),
		PERFORMANCE("Performance"),
		GRAPHICS("Graphics"),
		CONTROLS("Controls"),
		HUD_CROSSHAIR("HUD & Crosshair"),
		MUSIC("Music"),
		PROFILES("Profiles & Mods");

		final String label;
		Section(String label) { this.label = label; }
	}

	private Section activeSection = Section.GENERAL;
	private int scrollOffset = 0;
	private String listeningBindTarget = null; // "clickgui", "settings", "music"
	private String draggingSliderId = null;
	private int sliderX, sliderW;
	private long openedAtMs;

	public NightfallSettingsScreen() {
		super(Component.literal("NIGHTFALL Settings"));
	}

	@Override
	protected void init() {
		super.init();
		openedAtMs = System.currentTimeMillis();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int px() { return Math.max(16, (this.width - pw()) / 2); }
	private int py() { return Math.max(16, (this.height - ph()) / 2); }
	private int pw() { return Math.min(620, this.width - 32); }
	private int ph() { return Math.min(370, this.height - 32); }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88040308);
		NightfallClient client = NightfallClient.getInstance();
		NightfallSettingsState cfg = client.getSettingsState();
		ThemeManager.ThemePreset theme = client.getThemeManager().getActiveTheme();
		int cornerR = Math.max(0, Math.min(14, cfg.cornerRadius));

		float anim = Math.min(1f, (System.currentTimeMillis() - openedAtMs) / 140f);
		int x = px();
		int y = (int) (py() + (1f - anim) * 10);
		int w = pw();
		int h = ph();

		RenderUtils.drawGlowPanel(g, x, y, w, h, cornerR, theme.background(), theme.accent(), theme.accentGlow(), cfg.purpleGlow);

		// Header
		RenderUtils.drawRoundedRect(g, x + 1, y + 1, w - 2, 38, Math.max(0, cornerR - 1), theme.panel());
		g.horizontalLine(x + 8, x + w - 9, y + 39, RenderUtils.withAlpha(theme.border(), 180));
		RenderUtils.drawCrescentLogo(g, x + 22, y + 19, 9, theme.accent(), theme.panel());
		g.text(this.font, cfg.watermarkText + " Settings", x + 38, y + 15, theme.textPrimary(), false);

		String hintText = "Press [*] or " + KeybindManager.formatKeyName(client.getKeybindManager().getSettingsKey()) + " to open Settings";
		int hintW = this.font.width(hintText) + 16;
		RenderUtils.drawRoundedRect(g, x + w - hintW - 36, y + 10, hintW, 18, 5, theme.panelAlt());
		g.centeredText(this.font, hintText, x + w - hintW / 2 - 36, y + 15, theme.textMuted());

		RenderUtils.drawRoundedRect(g, x + w - 28, y + 10, 18, 18, 5, theme.panelAlt());
		g.centeredText(this.font, "X", x + w - 19, y + 15, theme.textPrimary());

		int bodyY = y + 45;
		int bodyH = h - 53;
		int navW = 126;
		int sideCardW = 166;
		int centerW = w - navW - sideCardW - 28;

		int navX = x + 8;
		int centerX = navX + navW + 6;
		int sideX = centerX + centerW + 6;

		// Left Sidebar
		RenderUtils.drawRoundedRect(g, navX, bodyY, navW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		int ny = bodyY + 8;
		for (Section s : Section.values()) {
			boolean active = s == activeSection;
			boolean hov = RenderUtils.isHovered(mouseX, mouseY, navX + 6, ny, navW - 12, 24);
			if (active || hov) {
				RenderUtils.drawRoundedRect(g, navX + 6, ny, navW - 12, 24, 5, active ? RenderUtils.withAlpha(theme.accent(), 180) : theme.panelAlt());
			}
			g.text(this.font, s.label, navX + 12, ny + 8, active ? 0xFFFFFFFF : theme.textPrimary(), false);
			ny += 27;
		}

		// Center Settings List
		RenderUtils.drawRoundedRect(g, centerX, bodyY, centerW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		g.text(this.font, activeSection.label + " Settings", centerX + 12, bodyY + 10, theme.textPrimary(), false);
		g.horizontalLine(centerX + 10, centerX + centerW - 10, bodyY + 24, RenderUtils.withAlpha(theme.border(), 150));

		g.enableScissor(centerX + 4, bodyY + 28, centerX + centerW - 4, bodyY + bodyH - 8);
		List<SettingRow> rows = buildRows(client, cfg);
		int ry = bodyY + 32 - scrollOffset;
		for (SettingRow row : rows) {
			int rh = row.height();
			if (ry + rh >= bodyY + 26 && ry <= bodyY + bodyH) {
				row.render(g, this.font, centerX + 12, ry, centerW - 24, theme, mouseX, mouseY);
			}
			ry += rh + 6;
		}
		g.disableScissor();

		// Right Brand & Action Card
		RenderUtils.drawRoundedRect(g, sideX, bodyY, sideCardW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		int previewH = bodyH - 58;
		RenderUtils.drawRoundedRect(g, sideX + 8, bodyY + 8, sideCardW - 16, previewH, Math.max(2, cornerR - 3), 0xFF0A0714);
		RenderUtils.drawRoundedOutline(g, sideX + 8, bodyY + 8, sideCardW - 16, previewH, Math.max(2, cornerR - 3), RenderUtils.withAlpha(theme.accent(), 170));

		if (activeSection == Section.HUD_CROSSHAIR) {
			g.centeredText(this.font, "Crosshair Preview", sideX + sideCardW / 2, bodyY + 18, theme.textMuted());
			int cx = sideX + sideCardW / 2;
			int cy = bodyY + 8 + previewH / 2;
			drawCrosshairPreview(g, cx, cy, cfg);
		} else if (activeSection == Section.CUSTOMIZATION) {
			g.centeredText(this.font, "Client Look Preview", sideX + sideCardW / 2, bodyY + 18, theme.textMuted());
			int pxMini = sideX + 18;
			int pyMini = bodyY + 36;
			int pwMini = sideCardW - 36;
			RenderUtils.drawGlowPanel(g, pxMini, pyMini, pwMini, 74, Math.max(0, cornerR / 2), theme.panel(), theme.accent(), theme.accentGlow(), cfg.purpleGlow);
			g.text(this.font, cfg.watermarkText, pxMini + 8, pyMini + 8, theme.textPrimary(), false);
			g.text(this.font, "KillAura", pxMini + pwMini - 46, pyMini + 28, theme.textPrimary(), false);
			g.text(this.font, "Sprint", pxMini + pwMini - 38, pyMini + 40, theme.cyanAccent(), false);
			g.fill(pxMini + pwMini - 4, pyMini + 27, pxMini + pwMini - 2, pyMini + 51, theme.accent());
			g.centeredText(this.font, "Opacity " + Math.round(cfg.panelOpacity * 100) + "% | R=" + cfg.cornerRadius + "px", sideX + sideCardW / 2, pyMini + 92, theme.cyanAccent());
			g.centeredText(this.font, cfg.arrayListStyle, sideX + sideCardW / 2, pyMini + 106, theme.textMuted());
		} else {
			RenderUtils.drawCrescentLogo(g, sideX + sideCardW / 2, bodyY + 56, 24, theme.accent(), 0xFF0A0714);
			g.centeredText(this.font, cfg.watermarkText, sideX + sideCardW / 2, bodyY + 94, theme.textPrimary());
			g.centeredText(this.font, "Fabric 26.3 Client", sideX + sideCardW / 2, bodyY + 108, theme.textMuted());
			g.centeredText(this.font, "Profile: " + cfg.activeProfile, sideX + sideCardW / 2, bodyY + 128, theme.cyanAccent());
			g.centeredText(this.font, "Theme: " + theme.name(), sideX + sideCardW / 2, bodyY + 142, theme.textMuted());
		}

		int btnY = bodyY + bodyH - 42;
		RenderUtils.drawRoundedRect(g, sideX + 8, btnY, sideCardW - 16, 16, 4, theme.panelAlt());
		g.centeredText(this.font, "Reset to Default", sideX + sideCardW / 2, btnY + 4, theme.textPrimary());

		RenderUtils.drawRoundedRect(g, sideX + 8, btnY + 20, sideCardW - 16, 16, 4, theme.accent());
		g.centeredText(this.font, "Done", sideX + sideCardW / 2, btnY + 24, 0xFFFFFFFF);
	}

	private void drawCrosshairPreview(GuiGraphicsExtractor g, int cx, int cy, NightfallSettingsState cfg) {
		int color = cfg.crosshairColor;
		int len = cfg.crosshairSize;
		int gap = cfg.crosshairGap;
		int t = Math.max(1, cfg.crosshairThickness);
		int half = t / 2;
		switch (cfg.crosshairShape) {
			case "Dot" -> {
				int r = Math.max(1, len / 2);
				g.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, color);
			}
			case "T-Shape" -> {
				g.fill(cx - gap - len, cy - half, cx - gap, cy - half + t, color);
				g.fill(cx + gap + 1, cy - half, cx + gap + 1 + len, cy - half + t, color);
				g.fill(cx - half, cy + gap + 1, cx - half + t, cy + gap + 1 + len, color);
			}
			default -> {
				g.fill(cx - gap - len, cy - half, cx - gap, cy - half + t, color);
				g.fill(cx + gap + 1, cy - half, cx + gap + 1 + len, cy - half + t, color);
				g.fill(cx - half, cy - gap - len, cx - half + t, cy - gap, color);
				g.fill(cx - half, cy + gap + 1, cx - half + t, cy + gap + 1 + len, color);
			}
		}
	}

	private List<SettingRow> buildRows(NightfallClient client, NightfallSettingsState cfg) {
		List<SettingRow> rows = new ArrayList<>();
		KeybindManager km = client.getKeybindManager();

		switch (activeSection) {
			case GENERAL -> {
				rows.add(toggleRow("Smooth FPS", cfg.smoothFps, () -> cfg.smoothFps = !cfg.smoothFps));
				rows.add(toggleRow("Better Clouds", cfg.betterClouds, () -> cfg.betterClouds = !cfg.betterClouds));
				rows.add(toggleRow("Dynamic Lights", cfg.dynamicLights, () -> cfg.dynamicLights = !cfg.dynamicLights));
				rows.add(toggleRow("Auto Save Config", cfg.autoSaveConfig, () -> cfg.autoSaveConfig = !cfg.autoSaveConfig));
				rows.add(toggleRow("Hide Status Tags", cfg.hideModuleStatusTags, () -> cfg.hideModuleStatusTags = !cfg.hideModuleStatusTags));
				rows.add(modeRow("Chat Style", cfg.chatStyle, () -> {
					cfg.chatStyle = switch (cfg.chatStyle) {
						case "Nightfall" -> "Compact";
						case "Compact" -> "Classic";
						default -> "Nightfall";
					};
				}));
				rows.add(sliderRow("guiScale", "GUI Scale", cfg.guiScaleMultiplier, 0.5, 2.0, String.format(java.util.Locale.ROOT, "%.1fx", cfg.guiScaleMultiplier),
					v -> cfg.guiScaleMultiplier = (float) (Math.round(v * 10.0) / 10.0)));
			}
			case CUSTOMIZATION -> {
				rows.add(modeRow("Theme Preset", client.getThemeManager().getBaseTheme().name(), () -> {
					var presets = client.getThemeManager().getPresets();
					int idx = 0;
					for (int i = 0; i < presets.size(); i++) {
						if (presets.get(i).id().equals(client.getThemeManager().getBaseTheme().id())) {
							idx = (i + 1) % presets.size();
							break;
						}
					}
					var next = presets.get(idx);
					client.getThemeManager().setThemeById(next.id());
					cfg.activeThemeId = next.id();
				}));
				rows.add(modeRow("Accent Color", accentColorName(cfg.customAccentColor), () -> {
					int[] colors = { 0, 0xFF9D4EDD, 0xFF38BDF8, 0xFFF43F5E, 0xFF10B981, 0xFFFBBF24, 0xFFE2E8F0 };
					int idx = 0;
					for (int i = 0; i < colors.length; i++) {
						if (colors[i] == cfg.customAccentColor) { idx = (i + 1) % colors.length; break; }
					}
					cfg.customAccentColor = colors[idx];
				}));
				rows.add(toggleRow("Rainbow Accent", cfg.rainbowAccent, () -> cfg.rainbowAccent = !cfg.rainbowAccent));
				rows.add(sliderRow("panelOpacity", "Panel Opacity", cfg.panelOpacity * 100.0, 50, 100, Math.round(cfg.panelOpacity * 100) + "%",
					v -> cfg.panelOpacity = (float) (Math.round(v) / 100.0)));
				rows.add(sliderRow("cornerRadius", "Corner Radius", cfg.cornerRadius, 0, 14, cfg.cornerRadius + "px",
					v -> cfg.cornerRadius = (int) Math.round(v)));
				rows.add(toggleRow("Purple Glow", cfg.purpleGlow, () -> {
					cfg.purpleGlow = !cfg.purpleGlow;
					client.getThemeManager().setGlowEnabled(cfg.purpleGlow);
				}));
				rows.add(sliderRow("glowIntensity", "Glow Intensity", cfg.glowIntensity * 100.0, 0, 200, Math.round(cfg.glowIntensity * 100) + "%",
					v -> cfg.glowIntensity = (float) (Math.round(v) / 100.0)));
				rows.add(modeRow("ArrayList Style", cfg.arrayListStyle, () -> {
					cfg.arrayListStyle = switch (cfg.arrayListStyle) {
						case "Right Tick" -> "Left Tick";
						case "Left Tick" -> "Glow Box";
						case "Glow Box" -> "Clean";
						default -> "Right Tick";
					};
				}));
				rows.add(modeRow("Watermark Text", cfg.watermarkText, () -> {
					cfg.watermarkText = switch (cfg.watermarkText) {
						case "NIGHTFALL" -> "NIGHTFALL 26.3";
						case "NIGHTFALL 26.3" -> "MOONLIGHT";
						case "MOONLIGHT" -> "ECLIPSE";
						default -> "NIGHTFALL";
					};
				}));
				rows.add(modeRow("Font Style", cfg.fontStyle, () -> {
					cfg.fontStyle = switch (cfg.fontStyle) {
						case "Modern Sans" -> "Sharp Mono";
						case "Sharp Mono" -> "Rounded";
						default -> "Modern Sans";
					};
				}));
			}
			case PERFORMANCE -> {
				rows.add(toggleRow("Lazy Chunk Updates", cfg.lazyChunkUpdates, () -> cfg.lazyChunkUpdates = !cfg.lazyChunkUpdates));
				rows.add(toggleRow("Reduce Particle Spam", cfg.reduceParticleSpam, () -> cfg.reduceParticleSpam = !cfg.reduceParticleSpam));
				rows.add(toggleRow("Entity Culling Hint", cfg.entityCullingHint, () -> cfg.entityCullingHint = !cfg.entityCullingHint));
				rows.add(toggleRow("Fast Menu Blur", cfg.fastMenuBlur, () -> cfg.fastMenuBlur = !cfg.fastMenuBlur));
				rows.add(sliderRow("unfocusedFps", "Unfocused FPS Cap", cfg.unfocusedFpsLimit, 10, 260, cfg.unfocusedFpsLimit + " FPS",
					v -> cfg.unfocusedFpsLimit = (int) Math.round(v)));
			}
			case GRAPHICS -> {
				rows.add(modeRow("Particles", cfg.particlesMode, () -> {
					cfg.particlesMode = switch (cfg.particlesMode) {
						case "All" -> "Decreased";
						case "Decreased" -> "Minimal";
						default -> "All";
					};
				}));
				rows.add(toggleRow("Animations", cfg.animationsEnabled, () -> cfg.animationsEnabled = !cfg.animationsEnabled));
				rows.add(sliderRow("animSpeed", "Animation Speed", cfg.animationSpeed, 0.25, 2.5, String.format(java.util.Locale.ROOT, "%.2fx", cfg.animationSpeed),
					v -> {
						cfg.animationSpeed = (float) (Math.round(v * 20.0) / 20.0);
						client.getThemeManager().setAnimationSpeed(cfg.animationSpeed);
					}));
				rows.add(toggleRow("Purple Glow", cfg.purpleGlow, () -> {
					cfg.purpleGlow = !cfg.purpleGlow;
					client.getThemeManager().setGlowEnabled(cfg.purpleGlow);
				}));
				rows.add(modeRow("Custom Font", cfg.fontStyle, () -> {
					cfg.fontStyle = switch (cfg.fontStyle) {
						case "Modern Sans" -> "Sharp Mono";
						case "Sharp Mono" -> "Rounded";
						default -> "Modern Sans";
					};
				}));
				rows.add(modeRow("Theme", client.getThemeManager().getBaseTheme().name(), () -> {
					var presets = client.getThemeManager().getPresets();
					int idx = 0;
					for (int i = 0; i < presets.size(); i++) {
						if (presets.get(i).id().equals(client.getThemeManager().getBaseTheme().id())) {
							idx = (i + 1) % presets.size();
							break;
						}
					}
					var next = presets.get(idx);
					client.getThemeManager().setThemeById(next.id());
					cfg.activeThemeId = next.id();
				}));
			}
			case CONTROLS -> {
				rows.add(actionRow("ClickGUI Shortcut", "clickgui".equals(listeningBindTarget) ? "Press any key..." : KeybindManager.formatKeyName(km.getClickGuiKey()),
					() -> listeningBindTarget = "clickgui"));
				rows.add(actionRow("Settings Shortcut", "settings".equals(listeningBindTarget) ? "Press any key..." : KeybindManager.formatKeyName(km.getSettingsKey()),
					() -> listeningBindTarget = "settings"));
				rows.add(toggleRow("Any-Layout [*] Key", km.isListenAsteriskChar(), () -> km.setListenAsteriskChar(!km.isListenAsteriskChar())));
				rows.add(actionRow("Music Player Key", "music".equals(listeningBindTarget) ? "Press any key..." : KeybindManager.formatKeyName(km.getMusicPlayerKey()),
					() -> listeningBindTarget = "music"));
			}
			case HUD_CROSSHAIR -> {
				rows.add(toggleRow("HUD Enabled", cfg.hudEnabled, () -> cfg.hudEnabled = !cfg.hudEnabled));
				rows.add(actionRow("Move HUD Elements", "Open Editor", () -> this.minecraft.setScreenAndShow(new NightfallHudEditorScreen(this))));
				rows.add(toggleRow("Notifications", cfg.notificationsEnabled, () -> {
					cfg.notificationsEnabled = !cfg.notificationsEnabled;
					client.getNotifications().setNotificationsEnabled(cfg.notificationsEnabled);
				}));
				rows.add(toggleRow("Custom Crosshair", cfg.customCrosshair, () -> cfg.customCrosshair = !cfg.customCrosshair));
				rows.add(modeRow("Crosshair Shape", cfg.crosshairShape, () -> {
					cfg.crosshairShape = switch (cfg.crosshairShape) {
						case "Cross" -> "Dot";
						case "Dot" -> "T-Shape";
						default -> "Cross";
					};
				}));
				rows.add(sliderRow("chSize", "Crosshair Size", cfg.crosshairSize, 2, 14, cfg.crosshairSize + "px",
					v -> cfg.crosshairSize = (int) Math.round(v)));
				rows.add(sliderRow("chGap", "Crosshair Gap", cfg.crosshairGap, 0, 8, cfg.crosshairGap + "px",
					v -> cfg.crosshairGap = (int) Math.round(v)));
				rows.add(sliderRow("chThick", "Crosshair Thickness", cfg.crosshairThickness, 1, 4, cfg.crosshairThickness + "px",
					v -> cfg.crosshairThickness = (int) Math.round(v)));
			}
			case MUSIC -> {
				rows.add(sliderRow("musicVol", "Music Volume", cfg.musicVolume * 100.0, 0, 100, (int) Math.round(cfg.musicVolume * 100) + "%",
					v -> cfg.musicVolume = (float) (v / 100.0)));
				rows.add(toggleRow("Pause Vanilla Music", cfg.musicPauseGameMusic, () -> cfg.musicPauseGameMusic = !cfg.musicPauseGameMusic));
				rows.add(toggleRow("Track Change Toast", cfg.musicShowOverlayToast, () -> cfg.musicShowOverlayToast = !cfg.musicShowOverlayToast));
				rows.add(actionRow("Open Music Player", "Open [M]", client::openMusicPlayer));
			}
			case PROFILES -> {
				rows.add(modeRow("Active Profile", cfg.activeProfile, () -> {
					List<String> list = new ArrayList<>(List.of("default", "pvp", "survival", "minimal"));
					for (String p : client.getConfigManager().listProfiles()) {
						if (!list.contains(p)) list.add(p);
					}
					int idx = (list.indexOf(cfg.activeProfile) + 1) % list.size();
					String next = list.get(idx);
					client.getConfigManager().saveProfile(cfg.activeProfile);
					client.getConfigManager().loadProfile(next);
					client.getNotifications().push("Profile", "Switched to " + next, true);
				}));
				rows.add(actionRow("Save Current Profile", "Save JSON", () -> {
					client.getConfigManager().saveAll();
					client.getNotifications().push("Config", "Saved profile " + cfg.activeProfile, true);
				}));
				for (Module m : client.getModuleManager().getModules()) {
					rows.add(toggleRow("Show " + m.getName() + " in HUD", m.isDrawn(), () -> m.setDrawn(!m.isDrawn())));
				}
			}
		}
		return rows;
	}

	private static String accentColorName(int argb) {
		return switch (argb) {
			case 0 -> "Theme Default";
			case 0xFF9D4EDD -> "Neon Purple";
			case 0xFF38BDF8 -> "Cyan Glow";
			case 0xFFF43F5E -> "Crimson";
			case 0xFF10B981 -> "Emerald";
			case 0xFFFBBF24 -> "Amber Gold";
			case 0xFFE2E8F0 -> "Ice White";
			default -> "Custom";
		};
	}

	private interface SettingRow {
		String id();
		int height();
		void render(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, ThemeManager.ThemePreset theme, int mouseX, int mouseY);
		boolean onClick(double mouseX, double mouseY, int x, int y, int w);
		default void onDrag(double mouseX, int x, int w) {}
	}

	private SettingRow toggleRow(String label, boolean value, Runnable action) {
		return new SettingRow() {
			@Override public String id() { return label; }
			@Override public int height() { return 20; }
			@Override public void render(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, ThemeManager.ThemePreset theme, int mouseX, int mouseY) {
				g.text(font, label, x, y + 6, theme.textPrimary(), false);
				int sx = x + w - 26;
				RenderUtils.drawRoundedRect(g, sx, y + 4, 24, 12, 6, value ? theme.accent() : 0xFF2B243D);
				RenderUtils.drawRoundedRect(g, value ? sx + 14 : sx + 2, y + 6, 8, 8, 4, 0xFFFFFFFF);
			}
			@Override public boolean onClick(double mouseX, double mouseY, int x, int y, int w) {
				action.run();
				return true;
			}
		};
	}

	private SettingRow modeRow(String label, String value, Runnable action) {
		return new SettingRow() {
			@Override public String id() { return label; }
			@Override public int height() { return 20; }
			@Override public void render(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, ThemeManager.ThemePreset theme, int mouseX, int mouseY) {
				g.text(font, label, x, y + 6, theme.textPrimary(), false);
				int bw = Math.max(78, font.width(value) + 14);
				RenderUtils.drawRoundedRect(g, x + w - bw, y + 2, bw, 16, 4, theme.panelAlt());
				RenderUtils.drawRoundedOutline(g, x + w - bw, y + 2, bw, 16, 4, theme.border());
				g.centeredText(font, value, x + w - bw / 2, y + 6, theme.cyanAccent());
			}
			@Override public boolean onClick(double mouseX, double mouseY, int x, int y, int w) {
				action.run();
				return true;
			}
		};
	}

	private SettingRow actionRow(String label, String btnText, Runnable action) {
		return modeRow(label, btnText, action);
	}

	private SettingRow sliderRow(String id, String label, double val, double min, double max, String display, java.util.function.DoubleConsumer setter) {
		return new SettingRow() {
			@Override public String id() { return id; }
			@Override public int height() { return 28; }
			@Override public void render(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, ThemeManager.ThemePreset theme, int mouseX, int mouseY) {
				g.text(font, label, x, y + 2, theme.textPrimary(), false);
				g.text(font, display, x + w - font.width(display), y + 2, theme.cyanAccent(), false);
				int barY = y + 15;
				RenderUtils.drawRoundedRect(g, x, barY, w, 6, 3, 0xFF1F1633);
				double ratio = Math.max(0.0, Math.min(1.0, (val - min) / Math.max(0.0001, max - min)));
				int fillW = (int) Math.round(w * ratio);
				RenderUtils.drawRoundedRect(g, x, barY, Math.max(6, fillW), 6, 3, theme.accent());
				RenderUtils.drawRoundedRect(g, x + Math.max(0, fillW - 4), barY - 2, 8, 10, 4, 0xFFFFFFFF);
			}
			@Override public boolean onClick(double mouseX, double mouseY, int x, int y, int w) {
				draggingSliderId = id;
				sliderX = x;
				sliderW = w;
				onDrag(mouseX, x, w);
				return true;
			}
			@Override public void onDrag(double mouseX, int x, int w) {
				double ratio = Math.max(0.0, Math.min(1.0, (mouseX - x) / Math.max(1, w)));
				setter.accept(min + ratio * (max - min));
			}
		};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		NightfallClient client = NightfallClient.getInstance();
		NightfallSettingsState cfg = client.getSettingsState();

		int x = px();
		int y = py();
		int w = pw();
		int h = ph();

		// Close X
		if (RenderUtils.isHovered(mouseX, mouseY, x + w - 28, y + 10, 18, 18)) {
			this.onClose();
			return true;
		}

		int bodyY = y + 45;
		int bodyH = h - 53;
		int navW = 126;
		int sideCardW = 166;
		int centerW = w - navW - sideCardW - 28;
		int navX = x + 8;
		int centerX = navX + navW + 6;
		int sideX = centerX + centerW + 6;

		// Sidebar clicks
		int ny = bodyY + 8;
		for (Section s : Section.values()) {
			if (RenderUtils.isHovered(mouseX, mouseY, navX + 6, ny, navW - 12, 24)) {
				activeSection = s;
				scrollOffset = 0;
				listeningBindTarget = null;
				return true;
			}
			ny += 27;
		}

		// Right action buttons
		int btnY = bodyY + bodyH - 42;
		if (RenderUtils.isHovered(mouseX, mouseY, sideX + 8, btnY, sideCardW - 16, 16)) {
			cfg.resetToDefaults();
			client.getThemeManager().setThemeById(cfg.activeThemeId);
			client.getThemeManager().setGlowEnabled(cfg.purpleGlow);
			client.getNotifications().push("Settings", "Reset NIGHTFALL settings to default", true);
			return true;
		}
		if (RenderUtils.isHovered(mouseX, mouseY, sideX + 8, btnY + 20, sideCardW - 16, 16)) {
			this.onClose();
			return true;
		}

		// Center settings clicks
		if (RenderUtils.isHovered(mouseX, mouseY, centerX, bodyY + 28, centerW, bodyH - 36)) {
			List<SettingRow> rows = buildRows(client, cfg);
			int ry = bodyY + 32 - scrollOffset;
			for (SettingRow row : rows) {
				int rh = row.height();
				if (ry + rh >= bodyY + 28 && ry <= bodyY + bodyH - 8
					&& RenderUtils.isHovered(mouseX, mouseY, centerX + 12, ry, centerW - 24, rh)) {
					return row.onClick(mouseX, mouseY, centerX + 12, ry, centerW - 24);
				}
				ry += rh + 6;
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingSliderId != null) {
			NightfallClient client = NightfallClient.getInstance();
			List<SettingRow> rows = buildRows(client, client.getSettingsState());
			for (SettingRow row : rows) {
				if (draggingSliderId.equals(row.id())) {
					row.onDrag(event.x(), sliderX, sliderW);
					break;
				}
			}
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingSliderId = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scrollOffset = Math.max(0, scrollOffset - (int) (scrollY * 18));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (listeningBindTarget != null) {
			NightfallClient client = NightfallClient.getInstance();
			int nextKey = (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE) ? 0 : key;
			switch (listeningBindTarget) {
				case "clickgui" -> {
					if (nextKey != 0) client.getKeybindManager().setClickGuiKey(nextKey);
				}
				case "settings" -> client.getKeybindManager().setSettingsKey(nextKey);
				case "music" -> client.getKeybindManager().setMusicPlayerKey(nextKey);
			}
			listeningBindTarget = null;
			return true;
		}
		if (key == NightfallClient.getInstance().getKeybindManager().getSettingsKey()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null && client.getSettingsState().autoSaveConfig) {
			client.getConfigManager().saveClientSettings();
		}
		super.onClose();
	}
}
