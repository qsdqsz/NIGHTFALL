package net.nightfall.client.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.music.MusicTrack;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HudManager {
	public static final class HudWidget {
		public final String id;
		public final String label;
		public int x;
		public int y;
		public int width;
		public int height;
		public boolean visible;

		public HudWidget(String id, String label, int x, int y, int width, int height, boolean visible) {
			this.id = id;
			this.label = label;
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
			this.visible = visible;
		}
	}

	private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
	private final Map<String, HudWidget> widgets = new LinkedHashMap<>();
	private String itemCounterQuery = "obsidian";
	private String welcomeTemplate = "Welcome to NIGHTFALL, %s";
	private boolean useRealClock = true;

	public HudManager() {
		register(new HudWidget("watermark", "Watermark & Telemetry", 8, 8, 178, 34, true));
		register(new HudWidget("arraylist", "Enabled Modules", -1, 38, 120, 120, true));
		register(new HudWidget("keystrokes", "Keystrokes", 8, 52, 78, 72, true));
		register(new HudWidget("targethud", "Target HUD", 8, 134, 152, 44, true));
		register(new HudWidget("nowplaying", "Now Playing", -1, 8, 176, 26, true));
		register(new HudWidget("armor", "Armor HUD", 8, 188, 92, 24, false));
		register(new HudWidget("combatinfo", "Combat Info", 8, 218, 138, 40, false));
		register(new HudWidget("potions", "Potion HUD", 8, 266, 130, 32, false));
		register(new HudWidget("radar", "Entity Radar", -1, 168, 76, 76, false));
		register(new HudWidget("speedometer", "Speedometer", 170, 8, 98, 20, false));
		register(new HudWidget("totems", "Totem Counter", 170, 34, 62, 22, false));
		register(new HudWidget("durability", "Durability", 170, 62, 110, 22, false));
		register(new HudWidget("clock", "Clock", 170, 90, 90, 20, false));
		register(new HudWidget("biome", "Biome HUD", 170, 116, 112, 20, false));
		register(new HudWidget("direction", "Direction HUD", 170, 142, 118, 20, false));
		register(new HudWidget("serverinfo", "Server Info", 170, 168, 136, 22, false));
		register(new HudWidget("itemcounter", "Item Counter", 170, 196, 108, 22, false));
		register(new HudWidget("welcome", "Welcome Message", 280, 8, 164, 20, false));
	}

	private void register(HudWidget widget) {
		widgets.put(widget.id, widget);
	}

	public Map<String, HudWidget> getWidgets() {
		return widgets;
	}

	public HudWidget getWidget(String id) {
		return widgets.get(id);
	}

	public void setItemCounterQuery(String query) {
		if (query != null && !query.isBlank()) this.itemCounterQuery = query.trim().toLowerCase(Locale.ROOT);
	}

	public void setWelcomeTemplate(String template) {
		if (template != null && !template.isBlank()) this.welcomeTemplate = template;
	}

	public void setUseRealClock(boolean useRealClock) {
		this.useRealClock = useRealClock;
	}

	public void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		NightfallSettingsState cfg = client.getSettingsState();
		if (!cfg.hudEnabled) return;

		Font font = mc.font;
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		ThemeManager.ThemePreset theme = client.getThemeManager().getActiveTheme();

		if (cfg.customCrosshair && mc.gui.screen() == null) {
			renderCustomCrosshair(g, sw / 2, sh / 2, cfg);
		}

		// 1. Watermark + FPS + Ping + CPS + Coordinates
		HudWidget wm = widgets.get("watermark");
		if (wm != null && wm.visible && (cfg.showWatermark || cfg.showFps || cfg.showPing || cfg.showCps || cfg.showCoords)) {
			LocalPlayer player = mc.player;
			int ping = resolvePing(mc, player);
			StringBuilder line1 = new StringBuilder();
			if (cfg.showWatermark) line1.append(cfg.watermarkText);
			if (cfg.showFps) {
				if (!line1.isEmpty()) line1.append("  |  ");
				line1.append("FPS: ").append(mc.getFps());
			}
			if (cfg.showPing) {
				if (!line1.isEmpty()) line1.append("  |  ");
				line1.append(ping).append("ms");
			}
			if (cfg.showCps) {
				if (!line1.isEmpty()) line1.append("  |  ");
				line1.append("CPS: ").append(client.getLeftCps()).append("/").append(client.getRightCps());
			}
			String line2 = "";
			if (cfg.showCoords && player != null) {
				line2 = String.format(Locale.ROOT, "XYZ: %.1f / %.1f / %.1f", player.getX(), player.getY(), player.getZ());
			}
			int boxW = Math.max(40, Math.max(font.width(line1.toString()), font.width(line2)) + 16);
			int boxH = line2.isEmpty() ? 18 : 30;
			wm.width = boxW;
			wm.height = boxH;
			int wx = resolveX(wm, sw);
			drawPanel(g, wx, wm.y, boxW, boxH, theme);
			g.fill(wx + 3, wm.y + 4, wx + 5, wm.y + boxH - 4, theme.accent());
			if (!line1.isEmpty()) g.text(font, line1.toString(), wx + 10, wm.y + 5, theme.textPrimary(), false);
			if (!line2.isEmpty()) g.text(font, line2, wx + 10, wm.y + (line1.isEmpty() ? 5 : 17), theme.cyanAccent(), false);
		}

		// 2. Now Playing pill/card
		HudWidget np = widgets.get("nowplaying");
		MusicTrack track = client.getMusicManager().getCurrentTrack();
		if (np != null && np.visible && cfg.showNowPlaying && track != null) {
			String npText = "♪ " + track.artist() + " - " + track.title();
			int nw = Math.max(120, font.width(npText) + 18);
			np.width = nw;
			np.height = 22;
			int nx = resolveX(np, sw);
			drawPanel(g, nx, np.y, nw, 22, theme);
			g.text(font, npText, nx + 9, np.y + 7, theme.textPrimary(), false);
		}

		// 3. Enabled Modules ArrayList
		HudWidget arr = widgets.get("arraylist");
		if (arr != null && arr.visible && cfg.showModuleList) {
			List<Module> enabled = new ArrayList<>();
			for (Module m : client.getModuleManager().getModules()) {
				if (m.isEnabled() && m.isDrawn() && m.getCategory() != Category.HUD) {
					enabled.add(m);
				}
			}
			enabled.sort(Comparator.comparingInt((Module m) -> {
				String tag = m.getHudTag();
				String full = tag.isEmpty() ? m.getName() : m.getName() + " " + tag;
				return -font.width(full);
			}));

			int baseX = arr.x < 0 ? sw - 8 : arr.x + arr.width;
			int y = arr.y;
			int maxW = 60;
			String style = cfg.arrayListStyle != null ? cfg.arrayListStyle : "Right Tick";
			for (int i = 0; i < Math.min(enabled.size(), 18); i++) {
				Module m = enabled.get(i);
				String tag = m.getHudTag();
				String text = tag.isEmpty() ? m.getName() : m.getName() + " " + tag;
				int tw = font.width(text);
				maxW = Math.max(maxW, tw + 10);
				int rx = baseX - tw - 10;
				g.fill(rx, y, baseX, y + 12, RenderUtils.withAlpha(theme.background(), Math.round(185 * cfg.panelOpacity)));
				if ("Left Tick".equals(style)) {
					g.fill(rx, y, rx + 2, y + 12, theme.accent());
				} else if ("Glow Box".equals(style)) {
					g.horizontalLine(rx, baseX - 1, y, RenderUtils.withAlpha(theme.accent(), 140));
					g.horizontalLine(rx, baseX - 1, y + 11, RenderUtils.withAlpha(theme.accent(), 140));
					g.fill(baseX - 2, y, baseX, y + 12, theme.accent());
				} else if ("Right Tick".equals(style)) {
					g.fill(baseX - 2, y, baseX, y + 12, theme.accent());
				}
				g.text(font, m.getName(), rx + 4, y + 2, theme.textPrimary(), false);
				if (!tag.isEmpty()) {
					g.text(font, tag, rx + 4 + font.width(m.getName() + " "), y + 2, theme.cyanAccent(), false);
				}
				y += 12;
			}
			arr.width = maxW;
			arr.height = Math.max(18, y - arr.y);
		}

		// 4. Keystrokes
		HudWidget ks = widgets.get("keystrokes");
		if (ks != null && ks.visible && cfg.showKeystrokes) {
			int x = resolveX(ks, sw);
			int y = ks.y;
			int keySize = 22;
			int gap = 2;
			drawKeyCap(g, font, x + keySize + gap, y, keySize, keySize, "W", mc.options.keyUp.isDown(), theme);
			drawKeyCap(g, font, x, y + keySize + gap, keySize, keySize, "A", mc.options.keyLeft.isDown(), theme);
			drawKeyCap(g, font, x + keySize + gap, y + keySize + gap, keySize, keySize, "S", mc.options.keyDown.isDown(), theme);
			drawKeyCap(g, font, x + (keySize + gap) * 2, y + keySize + gap, keySize, keySize, "D", mc.options.keyRight.isDown(), theme);
			drawKeyCap(g, font, x, y + (keySize + gap) * 2, keySize * 3 + gap * 2, 16, "SPACE", mc.options.keyJump.isDown(), theme);
			ks.width = keySize * 3 + gap * 2;
			ks.height = (keySize + gap) * 2 + 16;
		}

		// 5. Target HUD
		HudWidget th = widgets.get("targethud");
		if (th != null && th.visible && cfg.showTargetHud && mc.crosshairPickEntity instanceof LivingEntity target) {
			int tx = resolveX(th, sw);
			drawPanel(g, tx, th.y, th.width, th.height, theme);
			String tName = target.getName().getString();
			if (tName.length() > 16) tName = tName.substring(0, 15) + "...";
			g.text(font, tName, tx + 8, th.y + 6, theme.textPrimary(), false);
			float hp = target.getHealth();
			float maxHp = Math.max(1f, target.getMaxHealth());
			float ratio = Math.max(0f, Math.min(1f, hp / maxHp));
			g.text(font, String.format(Locale.ROOT, "%.1f HP", hp), tx + 8, th.y + 18, theme.cyanAccent(), false);
			int barX = tx + 8;
			int barY = th.y + 31;
			int barW = th.width - 16;
			g.fill(barX, barY, barX + barW, barY + 5, 0xFF1F1633);
			g.fill(barX, barY, barX + (int) (barW * ratio), barY + 5, theme.accent());
		}

		// 6. Armor HUD
		HudWidget armor = widgets.get("armor");
		if (armor != null && armor.visible && mc.player != null) {
			int ax = resolveX(armor, sw);
			armor.width = 88;
			armor.height = 24;
			drawPanel(g, ax, armor.y, armor.width, armor.height, theme);
			EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
			for (int i = 0; i < slots.length; i++) {
				ItemStack st = mc.player.getItemBySlot(slots[i]);
				if (!st.isEmpty()) {
					int ix = ax + 6 + i * 20;
					g.item(st, ix, armor.y + 4);
					g.itemDecorations(font, st, ix, armor.y + 4);
				}
			}
		}

		// 7. Combat Info
		HudWidget ci = widgets.get("combatinfo");
		if (ci != null && ci.visible) {
			int cx = resolveX(ci, sw);
			ci.width = 142;
			ci.height = 40;
			drawPanel(g, cx, ci.y, ci.width, ci.height, theme);
			boolean ka = isModuleOn(client, "KillAura");
			boolean ac = isModuleOn(client, "Crystal Aura") || isModuleOn(client, "Auto Crystal");
			boolean at = isModuleOn(client, "Auto Totem");
			boolean sr = isModuleOn(client, "Surround");
			g.text(font, "Combat Info", cx + 8, ci.y + 5, theme.textPrimary(), false);
			g.text(font, "KA:" + (ka ? "ON" : "OFF") + "  CA:" + (ac ? "ON" : "OFF"), cx + 8, ci.y + 17, ka || ac ? theme.cyanAccent() : theme.textMuted(), false);
			g.text(font, "AT:" + (at ? "ON" : "OFF") + "  SR:" + (sr ? "ON" : "OFF"), cx + 8, ci.y + 28, at || sr ? theme.accent() : theme.textMuted(), false);
		}

		// 8. Potion HUD
		HudWidget potions = widgets.get("potions");
		if (potions != null && potions.visible && mc.player != null) {
			var effects = mc.player.getActiveEffects();
			if (!effects.isEmpty()) {
				int px = resolveX(potions, sw);
				int rowH = 12;
				int h = Math.max(20, effects.size() * rowH + 8);
				int maxW = 104;
				for (MobEffectInstance inst : effects) {
					String line = formatPotionLine(inst);
					maxW = Math.max(maxW, font.width(line) + 14);
				}
				potions.width = maxW;
				potions.height = h;
				drawPanel(g, px, potions.y, maxW, h, theme);
				int y = potions.y + 5;
				for (MobEffectInstance inst : effects) {
					g.text(font, formatPotionLine(inst), px + 7, y, theme.textPrimary(), false);
					y += rowH;
				}
			}
		}

		// 9. Entity Radar
		HudWidget radar = widgets.get("radar");
		if (radar != null && radar.visible && mc.player != null && mc.level != null) {
			int rx = resolveX(radar, sw);
			int size = 76;
			radar.width = size;
			radar.height = size;
			drawPanel(g, rx, radar.y, size, size, theme);
			int cx = rx + size / 2;
			int cy = radar.y + size / 2;
			g.horizontalLine(rx + 6, rx + size - 7, cy, RenderUtils.withAlpha(theme.border(), 140));
			g.verticalLine(cx, radar.y + 6, radar.y + size - 7, RenderUtils.withAlpha(theme.border(), 140));
			g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
			double yawRad = Math.toRadians(mc.player.getYRot() + 180.0);
			double cos = Math.cos(yawRad);
			double sin = Math.sin(yawRad);
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity) || e == mc.player) continue;
				double dx = e.getX() - mc.player.getX();
				double dz = e.getZ() - mc.player.getZ();
				double rotX = dx * cos - dz * sin;
				double rotZ = dx * sin + dz * cos;
				int px = cx + (int) Mth.clamp(rotX * 0.85, -(size / 2 - 4), size / 2 - 4);
				int py = cy + (int) Mth.clamp(rotZ * 0.85, -(size / 2 - 4), size / 2 - 4);
				int dotColor = e instanceof Player ? 0xFF38BDF8 : (e instanceof Monster ? 0xFFF43F5E : 0xFF34D399);
				g.fill(px - 1, py - 1, px + 2, py + 2, dotColor);
			}
		}

		// 10-18. Compact Telemetry & Info Widgets
		if (mc.player != null) {
			double bps = mc.player.getDeltaMovement().horizontalDistance() * 20.0;
			renderSimpleLabelWidget(g, font, sw, widgets.get("speedometer"), String.format(Locale.ROOT, "Speed: %.2f b/s", bps), theme);

			int totems = countItem(mc.player, Items.TOTEM_OF_UNDYING);
			HudWidget tot = widgets.get("totems");
			if (tot != null && tot.visible) {
				int tx = resolveX(tot, sw);
				tot.width = 56;
				tot.height = 22;
				drawPanel(g, tx, tot.y, 56, 22, theme);
				g.item(new ItemStack(Items.TOTEM_OF_UNDYING), tx + 4, tot.y + 3);
				g.text(font, "x" + totems, tx + 24, tot.y + 7, totems > 0 ? theme.cyanAccent() : 0xFFF43F5E, false);
			}

			HudWidget dur = widgets.get("durability");
			if (dur != null && dur.visible) {
				ItemStack held = mc.player.getMainHandItem();
				String txt = held.isDamageableItem()
					? String.format(Locale.ROOT, "Dur: %d/%d", held.getMaxDamage() - held.getDamageValue(), held.getMaxDamage())
					: "Dur: --";
				renderSimpleLabelWidget(g, font, sw, dur, txt, theme);
			}

			String timeText = useRealClock
				? "Time: " + LocalTime.now().format(CLOCK_FMT)
				: "DayTicks: " + (mc.level != null ? (mc.level.getDefaultClockTime() % 24000L) : 0L);
			renderSimpleLabelWidget(g, font, sw, widgets.get("clock"), timeText, theme);

			if (mc.level != null) {
				String biomeRaw = mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
					.map(k -> k.identifier().getPath().replace('_', ' '))
					.orElse("unknown");
				renderSimpleLabelWidget(g, font, sw, widgets.get("biome"), "Biome: " + biomeRaw, theme);
			}

			Direction dir = mc.player.getDirection();
			float yaw = Mth.wrapDegrees(mc.player.getYRot());
			renderSimpleLabelWidget(g, font, sw, widgets.get("direction"), String.format(Locale.ROOT, "Facing: %s (%.0f°)", dir.getName(), yaw), theme);

			String serverLabel = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer";
			float tps = mc.level != null ? mc.level.tickRateManager().tickrate() : 20.0f;
			renderSimpleLabelWidget(g, font, sw, widgets.get("serverinfo"), String.format(Locale.ROOT, "%s | %.1f TPS", serverLabel, tps), theme);

			int tracked = countMatchingItem(mc.player, itemCounterQuery);
			renderSimpleLabelWidget(g, font, sw, widgets.get("itemcounter"), itemCounterQuery + ": " + tracked, theme);

			renderSimpleLabelWidget(g, font, sw, widgets.get("welcome"),
				welcomeTemplate.replace("%s", mc.player.getName().getString()), theme);
		}

		client.getNotifications().render(g, font, sw, sh);
	}

	private void renderSimpleLabelWidget(GuiGraphicsExtractor g, Font font, int sw, HudWidget w, String text, ThemeManager.ThemePreset theme) {
		if (w == null || !w.visible) return;
		int bw = Math.max(58, font.width(text) + 14);
		w.width = bw;
		w.height = 18;
		int wx = resolveX(w, sw);
		drawPanel(g, wx, w.y, bw, 18, theme);
		g.text(font, text, wx + 7, w.y + 5, theme.textPrimary(), false);
	}

	private void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, ThemeManager.ThemePreset theme) {
		NightfallSettingsState cfg = NightfallClient.getInstance().getSettingsState();
		int radius = Math.max(0, Math.min(8, cfg.cornerRadius / 2));
		int alpha = Math.max(80, Math.min(245, Math.round(215 * cfg.panelOpacity)));
		RenderUtils.drawRoundedRect(g, x, y, w, h, radius, RenderUtils.withAlpha(theme.panel(), alpha));
		RenderUtils.drawRoundedOutline(g, x, y, w, h, radius, RenderUtils.withAlpha(theme.accent(), 165));
	}

	private int resolveX(HudWidget w, int sw) {
		return w.x < 0 ? sw - w.width - 8 : w.x;
	}

	private int resolvePing(Minecraft mc, LocalPlayer player) {
		if (player != null && mc.getConnection() != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(player.getUUID());
			if (info != null) return info.getLatency();
		}
		return 0;
	}

	private boolean isModuleOn(NightfallClient client, String name) {
		Module m = client.getModuleManager().getByName(name);
		return m != null && m.isEnabled();
	}

	private String formatPotionLine(MobEffectInstance inst) {
		String name = inst.getEffect().value().getDisplayName().getString();
		int sec = Math.max(0, inst.getDuration() / 20);
		int min = sec / 60;
		int rem = sec % 60;
		String amp = inst.getAmplifier() > 0 ? " " + (inst.getAmplifier() + 1) : "";
		return String.format(Locale.ROOT, "%s%s %d:%02d", name, amp, min, rem);
	}

	private int countItem(LocalPlayer player, net.minecraft.world.item.Item item) {
		int total = player.getOffhandItem().is(item) ? player.getOffhandItem().getCount() : 0;
		for (int i = 0; i < 36; i++) {
			ItemStack s = player.getInventory().getItem(i);
			if (s.is(item)) total += s.getCount();
		}
		return total;
	}

	private int countMatchingItem(LocalPlayer player, String query) {
		int total = 0;
		if (player.getOffhandItem().getItem().toString().toLowerCase(Locale.ROOT).contains(query)) {
			total += player.getOffhandItem().getCount();
		}
		for (int i = 0; i < 36; i++) {
			ItemStack s = player.getInventory().getItem(i);
			if (!s.isEmpty() && s.getItem().toString().toLowerCase(Locale.ROOT).contains(query)) {
				total += s.getCount();
			}
		}
		return total;
	}

	private void drawKeyCap(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean pressed, ThemeManager.ThemePreset theme) {
		int bg = pressed ? RenderUtils.withAlpha(theme.accent(), 215) : RenderUtils.withAlpha(theme.panel(), 190);
		int border = pressed ? theme.cyanAccent() : RenderUtils.withAlpha(theme.border(), 190);
		RenderUtils.drawRoundedRect(g, x, y, w, h, 3, bg);
		RenderUtils.drawRoundedOutline(g, x, y, w, h, 3, border);
		g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, theme.textPrimary());
	}

	private void renderCustomCrosshair(GuiGraphicsExtractor g, int cx, int cy, NightfallSettingsState cfg) {
		int color = cfg.crosshairColor;
		int len = cfg.crosshairSize;
		int gap = cfg.crosshairGap;
		int t = Math.max(1, cfg.crosshairThickness);
		int halfT = t / 2;

		switch (cfg.crosshairShape) {
			case "Dot" -> {
				int r = Math.max(1, len / 2);
				g.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, color);
			}
			case "T-Shape" -> {
				g.fill(cx - gap - len, cy - halfT, cx - gap, cy - halfT + t, color);
				g.fill(cx + gap + 1, cy - halfT, cx + gap + 1 + len, cy - halfT + t, color);
				g.fill(cx - halfT, cy + gap + 1, cx - halfT + t, cy + gap + 1 + len, color);
			}
			default -> {
				g.fill(cx - gap - len, cy - halfT, cx - gap, cy - halfT + t, color);
				g.fill(cx + gap + 1, cy - halfT, cx + gap + 1 + len, cy - halfT + t, color);
				g.fill(cx - halfT, cy - gap - len, cx - halfT + t, cy - gap, color);
				g.fill(cx - halfT, cy + gap + 1, cx - halfT + t, cy + gap + 1 + len, color);
			}
		}
	}

	public JsonObject toJson() {
		JsonObject obj = new JsonObject();
		for (HudWidget w : widgets.values()) {
			JsonObject item = new JsonObject();
			item.addProperty("x", w.x);
			item.addProperty("y", w.y);
			item.addProperty("visible", w.visible);
			obj.add(w.id, item);
		}
		return obj;
	}

	public void fromJson(JsonObject obj) {
		if (obj == null) return;
		for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
			HudWidget w = widgets.get(entry.getKey());
			if (w != null && entry.getValue().isJsonObject()) {
				JsonObject item = entry.getValue().getAsJsonObject();
				if (item.has("x")) w.x = item.get("x").getAsInt();
				if (item.has("y")) w.y = item.get("y").getAsInt();
				if (item.has("visible")) w.visible = item.get("visible").getAsBoolean();
			}
		}
	}
}
