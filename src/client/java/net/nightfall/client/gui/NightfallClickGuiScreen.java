package net.nightfall.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.*;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.List;

public class NightfallClickGuiScreen extends Screen {
	private Category selectedCategory = Category.COMBAT;
	private Module selectedModule;
	private String searchQuery = "";
	private boolean searchFocused = false;
	private boolean bindingModuleKey = false;
	private StringSetting activeStringSetting = null;
	private NumberSetting draggingSlider = null;
	private int sliderBarX, sliderBarW;
	private int moduleScrollOffset = 0;
	private int settingScrollOffset = 0;
	private long openedAtMs;

	public NightfallClickGuiScreen() {
		super(Component.literal("NIGHTFALL ClickGUI"));
	}

	@Override
	protected void init() {
		super.init();
		openedAtMs = System.currentTimeMillis();
		List<Module> list = getFilteredModules();
		if (selectedModule == null && !list.isEmpty()) {
			selectedModule = list.get(0);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private List<Module> getFilteredModules() {
		NightfallClient client = NightfallClient.getInstance();
		if (!searchQuery.isBlank()) {
			return client.getModuleManager().search(searchQuery);
		}
		return client.getModuleManager().getByCategory(selectedCategory);
	}

	private int panelX() { return Math.max(16, (this.width - panelW()) / 2); }
	private int panelY() { return Math.max(16, (this.height - panelH()) / 2); }
	private int panelW() { return Math.min(640, this.width - 32); }
	private int panelH() { return Math.min(390, this.height - 32); }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88040308);
		NightfallClient client = NightfallClient.getInstance();
		ThemeManager.ThemePreset theme = client.getThemeManager().getActiveTheme();

		float openAnim = Math.min(1f, (System.currentTimeMillis() - openedAtMs) / 140f);
		int px = panelX();
		int py = (int) (panelY() + (1f - openAnim) * 10);
		int pw = panelW();
		int ph = panelH();

		int cornerR = Math.max(0, Math.min(14, client.getSettingsState().cornerRadius));
		RenderUtils.drawGlowPanel(g, px, py, pw, ph, cornerR, theme.background(), theme.accent(), theme.accentGlow(), client.getSettingsState().purpleGlow);

		// Header bar
		RenderUtils.drawRoundedRect(g, px + 1, py + 1, pw - 2, 42, Math.max(0, cornerR - 1), theme.panel());
		g.horizontalLine(px + 8, px + pw - 9, py + 43, RenderUtils.withAlpha(theme.border(), 180));
		RenderUtils.drawCrescentLogo(g, px + 24, py + 22, 10, theme.accent(), theme.panel());
		g.text(this.font, client.getSettingsState().watermarkText, px + 42, py + 12, theme.textPrimary(), false);
		g.text(this.font, "Minecraft 26.3 Client", px + 42, py + 24, theme.textMuted(), false);

		// Search input box
		int sx = px + 165;
		int sy = py + 11;
		int sw = Math.max(140, pw - 365);
		int sh = 20;
		RenderUtils.drawRoundedRect(g, sx, sy, sw, sh, 5, 0xFF0B0914);
		RenderUtils.drawRoundedOutline(g, sx, sy, sw, sh, 5, searchFocused ? theme.cyanAccent() : theme.border());
		String searchDisplay = searchQuery.isEmpty() && !searchFocused ? "Search modules..." : searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		g.text(this.font, searchDisplay, sx + 7, sy + 6, searchQuery.isEmpty() && !searchFocused ? theme.textMuted() : theme.textPrimary(), false);

		// Top right screen switcher buttons (Settings *, Music M, Close)
		int btnY = py + 11;
		int closeX = px + pw - 28;
		drawTopActionBtn(g, closeX, btnY, 20, 20, "X", theme, RenderUtils.isHovered(mouseX, mouseY, closeX, btnY, 20, 20));
		int musicX = closeX - 62;
		drawTopActionBtn(g, musicX, btnY, 56, 20, "Music [M]", theme, RenderUtils.isHovered(mouseX, mouseY, musicX, btnY, 56, 20));
		int setX = musicX - 72;
		drawTopActionBtn(g, setX, btnY, 66, 20, "Settings [*]", theme, RenderUtils.isHovered(mouseX, mouseY, setX, btnY, 66, 20));

		// Layout columns
		int bodyY = py + 48;
		int bodyH = ph - 56;
		int catW = 114;
		int listW = (pw - catW - 28) / 2;
		int inspW = pw - catW - listW - 28;

		int catX = px + 8;
		int listX = catX + catW + 6;
		int inspX = listX + listW + 6;

		// Category sidebar
		RenderUtils.drawRoundedRect(g, catX, bodyY, catW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		int cy = bodyY + 8;
		for (Category cat : Category.values()) {
			boolean active = searchQuery.isBlank() && cat == selectedCategory;
			boolean hovered = RenderUtils.isHovered(mouseX, mouseY, catX + 6, cy, catW - 12, 24);
			if (active || hovered) {
				RenderUtils.drawRoundedRect(g, catX + 6, cy, catW - 12, 24, 5, active ? RenderUtils.withAlpha(theme.accent(), 175) : theme.panelAlt());
			}
			int count = client.getModuleManager().getByCategory(cat).size();
			g.text(this.font, cat.getDisplayName(), catX + 14, cy + 8, active ? 0xFFFFFFFF : theme.textPrimary(), false);
			String countStr = String.valueOf(count);
			g.text(this.font, countStr, catX + catW - 14 - this.font.width(countStr), cy + 8, active ? 0xFFE9D5FF : theme.textMuted(), false);
			cy += 27;
		}

		// Profile & Save footer inside sidebar
		String profLabel = "Profile: " + client.getSettingsState().activeProfile;
		g.text(this.font, profLabel, catX + 10, bodyY + bodyH - 36, theme.textMuted(), false);
		RenderUtils.drawRoundedRect(g, catX + 8, bodyY + bodyH - 22, catW - 16, 16, 4, theme.panelAlt());
		g.centeredText(this.font, "Save Config", catX + catW / 2, bodyY + bodyH - 18, theme.cyanAccent());

		// Center Module List
		RenderUtils.drawRoundedRect(g, listX, bodyY, listW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		List<Module> modules = getFilteredModules();
		int maxScroll = Math.max(0, modules.size() * 28 - (bodyH - 12));
		moduleScrollOffset = Math.max(0, Math.min(moduleScrollOffset, maxScroll));

		g.enableScissor(listX + 2, bodyY + 4, listX + listW - 2, bodyY + bodyH - 4);
		int my = bodyY + 6 - moduleScrollOffset;
		if (modules.isEmpty()) {
			g.centeredText(this.font, "No matching modules", listX + listW / 2, bodyY + 32, theme.textMuted());
		} else {
			for (Module m : modules) {
				if (my + 26 >= bodyY && my <= bodyY + bodyH) {
					boolean sel = m == selectedModule;
					boolean hov = RenderUtils.isHovered(mouseX, mouseY, listX + 6, my, listW - 12, 24);
					int rowBg = sel ? theme.panelAlt() : (hov ? RenderUtils.withAlpha(theme.panelAlt(), 150) : 0xFF100C1B);
					RenderUtils.drawRoundedRect(g, listX + 6, my, listW - 12, 24, 5, rowBg);
					if (sel) {
						RenderUtils.drawRoundedOutline(g, listX + 6, my, listW - 12, 24, 5, theme.accent());
					}
					String title = m.getName();
					if (m.getStatus() == ModuleStatus.SERVER_DEPENDENT || m.getStatus() == ModuleStatus.PARTIAL) {
						title += " *";
					} else if (m.getStatus() == ModuleStatus.UNAVAILABLE) {
						title += " [N/A]";
					}
					g.text(this.font, title, listX + 13, my + 8, m.isEnabled() ? theme.textPrimary() : theme.textMuted(), false);

					// Toggle pill switch
					int swX = listX + listW - 38;
					int swY = my + 6;
					RenderUtils.drawRoundedRect(g, swX, swY, 24, 12, 6, m.isEnabled() ? theme.accent() : 0xFF2B243D);
					int knobX = m.isEnabled() ? swX + 14 : swX + 2;
					RenderUtils.drawRoundedRect(g, knobX, swY + 2, 8, 8, 4, 0xFFFFFFFF);
				}
				my += 28;
			}
		}
		g.disableScissor();

		// Right Inspector Panel
		RenderUtils.drawRoundedRect(g, inspX, bodyY, inspW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		if (selectedModule == null) {
			g.centeredText(this.font, "Select a module", inspX + inspW / 2, bodyY + 40, theme.textMuted());
			return;
		}

		int ix = inspX + 10;
		int iw = inspW - 20;
		int iy = bodyY + 10;

		g.text(this.font, selectedModule.getName(), ix, iy, theme.textPrimary(), false);
		String statusLabel = selectedModule.getStatus().getLabel();
		int statusColor = selectedModule.getStatus() == ModuleStatus.IMPLEMENTED ? theme.cyanAccent() : 0xFFFBBF24;
		g.text(this.font, statusLabel, inspX + inspW - 10 - this.font.width(statusLabel), iy, statusColor, false);
		iy += 14;

		List<net.minecraft.util.FormattedCharSequence> descLines = this.font.split(Component.literal(selectedModule.getDescription()), iw);
		for (net.minecraft.util.FormattedCharSequence line : descLines) {
			g.text(this.font, line, ix, iy, theme.textMuted(), false);
			iy += 10;
		}
		if (selectedModule.getStatus() != ModuleStatus.IMPLEMENTED) {
			List<net.minecraft.util.FormattedCharSequence> noteLines = this.font.split(Component.literal(selectedModule.getStatusNote()), iw);
			for (net.minecraft.util.FormattedCharSequence line : noteLines) {
				g.text(this.font, line, ix, iy, 0xFFFBBF24, false);
				iy += 10;
			}
		}
		iy += 4;

		// Action row: Toggle ON/OFF | Bind | HUD Drawn
		int thirdW = (iw - 8) / 3;
		RenderUtils.drawRoundedRect(g, ix, iy, thirdW, 18, 4, selectedModule.isEnabled() ? theme.accent() : theme.panelAlt());
		g.centeredText(this.font, selectedModule.isEnabled() ? "ON" : "OFF", ix + thirdW / 2, iy + 5, 0xFFFFFFFF);

		int bindX = ix + thirdW + 4;
		RenderUtils.drawRoundedRect(g, bindX, iy, thirdW, 18, 4, bindingModuleKey ? theme.accent() : theme.panelAlt());
		String bindText = bindingModuleKey ? "Key..." : selectedModule.getKeybindSetting().getKeyName();
		g.centeredText(this.font, bindText, bindX + thirdW / 2, iy + 5, theme.textPrimary());

		int hudX = bindX + thirdW + 4;
		RenderUtils.drawRoundedRect(g, hudX, iy, iw - thirdW * 2 - 8, 18, 4, theme.panelAlt());
		String drawnText = "HUD:" + (selectedModule.isDrawn() ? "On" : "Off");
		g.centeredText(this.font, drawnText, hudX + (iw - thirdW * 2 - 8) / 2, iy + 5, selectedModule.isDrawn() ? theme.cyanAccent() : theme.textMuted());
		iy += 24;

		g.horizontalLine(ix, ix + iw, iy, RenderUtils.withAlpha(theme.border(), 160));
		iy += 6;

		// Scrollable settings list
		int settingsTop = iy;
		int settingsBottom = bodyY + bodyH - 8;
		g.enableScissor(inspX + 4, settingsTop, inspX + inspW - 4, settingsBottom);
		int syPos = settingsTop - settingScrollOffset;
		for (Setting<?> s : selectedModule.getSettings()) {
			if (s == selectedModule.getKeybindSetting() || !s.isVisible()) continue;
			int rowH = (s instanceof NumberSetting) ? 30 : 22;
			if (syPos + rowH >= settingsTop && syPos <= settingsBottom) {
				renderSettingRow(g, s, ix, syPos, iw, theme);
			}
			syPos += rowH + 4;
		}
		g.disableScissor();
	}

	private void renderSettingRow(GuiGraphicsExtractor g, Setting<?> s, int x, int y, int w, ThemeManager.ThemePreset theme) {
		if (s instanceof BooleanSetting bs) {
			g.text(this.font, bs.getName(), x, y + 6, theme.textPrimary(), false);
			int sx = x + w - 26;
			RenderUtils.drawRoundedRect(g, sx, y + 4, 24, 12, 6, bs.get() ? theme.accent() : 0xFF2B243D);
			int kx = bs.get() ? sx + 14 : sx + 2;
			RenderUtils.drawRoundedRect(g, kx, y + 6, 8, 8, 4, 0xFFFFFFFF);
		} else if (s instanceof NumberSetting ns) {
			g.text(this.font, ns.getName(), x, y + 2, theme.textPrimary(), false);
			String val = ns.formatValue();
			g.text(this.font, val, x + w - this.font.width(val), y + 2, theme.cyanAccent(), false);
			int barY = y + 16;
			RenderUtils.drawRoundedRect(g, x, barY, w, 6, 3, 0xFF1F1633);
			double ratio = (ns.get() - ns.getMin()) / Math.max(0.0001, ns.getMax() - ns.getMin());
			int fillW = (int) Math.round(w * Math.max(0.0, Math.min(1.0, ratio)));
			RenderUtils.drawRoundedRect(g, x, barY, Math.max(6, fillW), 6, 3, theme.accent());
			RenderUtils.drawRoundedRect(g, x + Math.max(0, fillW - 4), barY - 2, 8, 10, 4, 0xFFFFFFFF);
		} else if (s instanceof ModeSetting ms) {
			g.text(this.font, ms.getName(), x, y + 6, theme.textPrimary(), false);
			String val = ms.get();
			int bw = Math.max(70, this.font.width(val) + 14);
			RenderUtils.drawRoundedRect(g, x + w - bw, y + 2, bw, 16, 4, theme.panelAlt());
			RenderUtils.drawRoundedOutline(g, x + w - bw, y + 2, bw, 16, 4, theme.border());
			g.centeredText(this.font, val, x + w - bw / 2, y + 6, theme.cyanAccent());
		} else if (s instanceof StringSetting ss) {
			g.text(this.font, ss.getName(), x, y + 6, theme.textPrimary(), false);
			int bw = Math.max(92, w / 2);
			RenderUtils.drawRoundedRect(g, x + w - bw, y + 2, bw, 16, 4, 0xFF0B0914);
			RenderUtils.drawRoundedOutline(g, x + w - bw, y + 2, bw, 16, 4, activeStringSetting == ss ? theme.cyanAccent() : theme.border());
			String txt = ss.get();
			if (txt.length() > 14) txt = txt.substring(txt.length() - 14);
			g.text(this.font, txt, x + w - bw + 5, y + 6, theme.textPrimary(), false);
		} else if (s instanceof ColorSetting cs) {
			g.text(this.font, cs.getName(), x, y + 6, theme.textPrimary(), false);
			RenderUtils.drawRoundedRect(g, x + w - 42, y + 3, 42, 14, 4, cs.get());
			RenderUtils.drawRoundedOutline(g, x + w - 42, y + 3, 42, 14, 4, 0xFFFFFFFF);
		}
	}

	private void drawTopActionBtn(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, ThemeManager.ThemePreset theme, boolean hovered) {
		RenderUtils.drawRoundedRect(g, x, y, w, h, 5, hovered ? theme.accent() : theme.panelAlt());
		RenderUtils.drawRoundedOutline(g, x, y, w, h, 5, theme.border());
		g.centeredText(this.font, label, x + w / 2, y + 6, theme.textPrimary());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();
		NightfallClient client = NightfallClient.getInstance();

		int px = panelX();
		int py = panelY();
		int pw = panelW();
		int ph = panelH();

		int sx = px + 165;
		int sy = py + 11;
		int sw = Math.max(140, pw - 365);
		searchFocused = RenderUtils.isHovered(mouseX, mouseY, sx, sy, sw, 20);
		activeStringSetting = null;

		int btnY = py + 11;
		int closeX = px + pw - 28;
		int musicX = closeX - 62;
		int setX = musicX - 72;
		if (RenderUtils.isHovered(mouseX, mouseY, closeX, btnY, 20, 20)) {
			this.onClose();
			return true;
		}
		if (RenderUtils.isHovered(mouseX, mouseY, musicX, btnY, 56, 20)) {
			client.openMusicPlayer();
			return true;
		}
		if (RenderUtils.isHovered(mouseX, mouseY, setX, btnY, 66, 20)) {
			client.openSettingsScreen();
			return true;
		}

		int bodyY = py + 48;
		int bodyH = ph - 56;
		int catW = 114;
		int listW = (pw - catW - 28) / 2;
		int inspW = pw - catW - listW - 28;
		int catX = px + 8;
		int listX = catX + catW + 6;
		int inspX = listX + listW + 6;

		// Category clicks
		int cy = bodyY + 8;
		for (Category cat : Category.values()) {
			if (RenderUtils.isHovered(mouseX, mouseY, catX + 6, cy, catW - 12, 24)) {
				selectedCategory = cat;
				searchQuery = "";
				moduleScrollOffset = 0;
				settingScrollOffset = 0;
				List<Module> list = getFilteredModules();
				selectedModule = list.isEmpty() ? null : list.get(0);
				return true;
			}
			cy += 27;
		}

		// Save config button
		if (RenderUtils.isHovered(mouseX, mouseY, catX + 8, bodyY + bodyH - 22, catW - 16, 16)) {
			client.getConfigManager().saveAll();
			client.getNotifications().push("Config", "Saved profile '" + client.getSettingsState().activeProfile + "'", true);
			return true;
		}

		// Module list clicks: left-click anywhere on row toggles immediately + selects; right-click selects only
		List<Module> modules = getFilteredModules();
		int my = bodyY + 6 - moduleScrollOffset;
		for (Module m : modules) {
			if (my + 24 >= bodyY + 4 && my <= bodyY + bodyH - 4
				&& RenderUtils.isHovered(mouseX, mouseY, listX + 6, my, listW - 12, 24)
				&& mouseY >= bodyY + 4 && mouseY <= bodyY + bodyH - 4) {
				if (button == 0) {
					m.toggle();
				}
				selectedModule = m;
				settingScrollOffset = 0;
				bindingModuleKey = false;
				return true;
			}
			my += 28;
		}

		// Inspector panel clicks
		if (selectedModule != null && RenderUtils.isHovered(mouseX, mouseY, inspX, bodyY, inspW, bodyH)) {
			int ix = inspX + 10;
			int iw = inspW - 20;
			int iy = bodyY + 24;
			iy += this.font.split(Component.literal(selectedModule.getDescription()), iw).size() * 10;
			if (selectedModule.getStatus() != ModuleStatus.IMPLEMENTED) {
				iy += this.font.split(Component.literal(selectedModule.getStatusNote()), iw).size() * 10;
			}
			iy += 4;

			int thirdW = (iw - 8) / 3;
			int bindX = ix + thirdW + 4;
			int hudX = bindX + thirdW + 4;
			if (RenderUtils.isHovered(mouseX, mouseY, ix, iy, thirdW, 18)) {
				selectedModule.toggle();
				return true;
			}
			if (RenderUtils.isHovered(mouseX, mouseY, bindX, iy, thirdW, 18)) {
				bindingModuleKey = !bindingModuleKey;
				return true;
			}
			if (RenderUtils.isHovered(mouseX, mouseY, hudX, iy, iw - thirdW * 2 - 8, 18)) {
				selectedModule.setDrawn(!selectedModule.isDrawn());
				return true;
			}
			iy += 30;

			int settingsTop = iy;
			int settingsBottom = bodyY + bodyH - 8;
			int syPos = settingsTop - settingScrollOffset;
			for (Setting<?> s : selectedModule.getSettings()) {
				if (s == selectedModule.getKeybindSetting() || !s.isVisible()) continue;
				int rowH = (s instanceof NumberSetting) ? 30 : 22;
				if (syPos + rowH >= settingsTop && syPos <= settingsBottom
					&& RenderUtils.isHovered(mouseX, mouseY, ix, syPos, iw, rowH)
					&& mouseY >= settingsTop && mouseY <= settingsBottom) {
					if (s instanceof BooleanSetting bs) {
						bs.toggle();
					} else if (s instanceof ModeSetting ms) {
						if (button == 1) ms.cyclePrev(); else ms.cycle();
					} else if (s instanceof NumberSetting ns) {
						draggingSlider = ns;
						sliderBarX = ix;
						sliderBarW = iw;
						updateSliderFromMouse(mouseX);
					} else if (s instanceof StringSetting ss) {
						activeStringSetting = ss;
					} else if (s instanceof ColorSetting cs) {
						int[] palette = { 0xFFC77DFF, 0xFF9D4EDD, 0xFF38BDF8, 0xFF22D3EE, 0xFFF43F5E, 0xFF10B981, 0xFFFBBF24 };
						int idx = 0;
						for (int i = 0; i < palette.length; i++) {
							if (palette[i] == cs.get()) { idx = (i + 1) % palette.length; break; }
						}
						cs.set(palette[idx]);
					}
					return true;
				}
				syPos += rowH + 4;
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingSlider != null) {
			updateSliderFromMouse(event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingSlider = null;
		return super.mouseReleased(event);
	}

	private void updateSliderFromMouse(double mouseX) {
		if (draggingSlider == null || sliderBarW <= 0) return;
		double ratio = Math.max(0.0, Math.min(1.0, (mouseX - sliderBarX) / sliderBarW));
		double next = draggingSlider.getMin() + ratio * (draggingSlider.getMax() - draggingSlider.getMin());
		draggingSlider.set(next);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int px = panelX();
		int pw = panelW();
		int catW = 114;
		int listW = (pw - catW - 28) / 2;
		int listX = px + 8 + catW + 6;
		if (mouseX >= listX && mouseX <= listX + listW) {
			moduleScrollOffset = Math.max(0, moduleScrollOffset - (int) (scrollY * 18));
			return true;
		}
		if (mouseX > listX + listW) {
			settingScrollOffset = Math.max(0, settingScrollOffset - (int) (scrollY * 16));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (bindingModuleKey && selectedModule != null) {
			if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) {
				selectedModule.setKeyCode(0);
			} else {
				selectedModule.setKeyCode(key);
			}
			bindingModuleKey = false;
			return true;
		}
		if (searchFocused) {
			if (key == InputConstants.KEY_BACKSPACE && !searchQuery.isEmpty()) {
				searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				moduleScrollOffset = 0;
				return true;
			}
			if (key == InputConstants.KEY_ESCAPE) {
				searchFocused = false;
				return true;
			}
		}
		if (activeStringSetting != null) {
			if (key == InputConstants.KEY_BACKSPACE) {
				String cur = activeStringSetting.get();
				if (!cur.isEmpty()) activeStringSetting.set(cur.substring(0, cur.length() - 1));
				return true;
			}
			if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_ESCAPE) {
				activeStringSetting = null;
				return true;
			}
		}
		if (key == NightfallClient.getInstance().getKeybindManager().getClickGuiKey()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused && event.isAllowedChatCharacter()) {
			searchQuery += event.codepointAsString();
			moduleScrollOffset = 0;
			return true;
		}
		if (activeStringSetting != null && event.isAllowedChatCharacter()) {
			activeStringSetting.set(activeStringSetting.get() + event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null && client.getSettingsState().autoSaveConfig) {
			client.getConfigManager().saveAll();
		}
		super.onClose();
	}
}
