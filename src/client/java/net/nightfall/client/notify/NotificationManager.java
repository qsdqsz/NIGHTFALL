package net.nightfall.client.notify;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;

import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;

public final class NotificationManager {
	public static final class Notification {
		public final String title;
		public final String message;
		public final boolean positive;
		public final long createdAtMs;
		public final long durationMs;

		public Notification(String title, String message, boolean positive, long durationMs) {
			this.title = title;
			this.message = message;
			this.positive = positive;
			this.createdAtMs = System.currentTimeMillis();
			this.durationMs = durationMs;
		}
	}

	private final CopyOnWriteArrayList<Notification> queue = new CopyOnWriteArrayList<>();
	private boolean notificationsEnabled = true;

	public boolean isNotificationsEnabled() {
		return notificationsEnabled;
	}

	public void setNotificationsEnabled(boolean notificationsEnabled) {
		this.notificationsEnabled = notificationsEnabled;
	}

	public void push(String title, String message, boolean positive) {
		if (!notificationsEnabled) return;
		queue.add(new Notification(title, message, positive, 2600L));
		while (queue.size() > 5) {
			queue.remove(0);
		}
	}

	public void render(GuiGraphicsExtractor graphics, Font font, int screenWidth, int screenHeight) {
		if (!notificationsEnabled || queue.isEmpty()) return;
		long now = System.currentTimeMillis();
		Iterator<Notification> it = queue.iterator();
		int offsetY = 0;
		ThemeManager.ThemePreset theme = NightfallClient.getInstance().getThemeManager().getActiveTheme();

		for (Notification n : queue) {
			long elapsed = now - n.createdAtMs;
			if (elapsed > n.durationMs) {
				queue.remove(n);
				continue;
			}
			float enter = Math.min(1f, elapsed / 180f);
			float exit = elapsed > n.durationMs - 260f ? Math.max(0f, (n.durationMs - elapsed) / 260f) : 1f;
			float alpha = enter * exit;

			int w = Math.max(152, Math.max(font.width(n.title), font.width(n.message)) + 26);
			int h = 32;
			int x = (int) (screenWidth - w - 12 + (1f - enter) * 40);
			int y = screenHeight - 54 - offsetY;

			int bg = RenderUtils.withAlpha(theme.panel(), (int) (232 * alpha));
			int border = RenderUtils.withAlpha(n.positive ? theme.accent() : 0xFF71717A, (int) (210 * alpha));
			RenderUtils.drawRoundedRect(graphics, x, y, w, h, 5, bg);
			RenderUtils.drawRoundedOutline(graphics, x, y, w, h, 5, border);
			graphics.fill(x + 3, y + 6, x + 5, y + h - 6, RenderUtils.withAlpha(n.positive ? theme.cyanAccent() : 0xFFEF4444, (int) (255 * alpha)));

			graphics.text(font, n.title, x + 11, y + 6, RenderUtils.withAlpha(theme.textPrimary(), (int) (255 * alpha)), false);
			graphics.text(font, n.message, x + 11, y + 18, RenderUtils.withAlpha(theme.textMuted(), (int) (235 * alpha)), false);

			offsetY += h + 6;
		}
	}
}
