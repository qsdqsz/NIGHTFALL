package net.nightfall.client.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class RenderUtils {
	private RenderUtils() {}

	public static int withAlpha(int argb, int alpha) {
		int clamped = Math.max(0, Math.min(255, alpha));
		return (clamped << 24) | (argb & 0x00FFFFFF);
	}

	public static int lerpColor(int a, int b, float t) {
		float f = Math.max(0f, Math.min(1f, t));
		int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
		int oa = (int) (aa + (ba - aa) * f);
		int or = (int) (ar + (br - ar) * f);
		int og = (int) (ag + (bg - ag) * f);
		int ob = (int) (ab + (bb - ab) * f);
		return (oa << 24) | (or << 16) | (og << 8) | ob;
	}

	public static void drawRoundedRect(GuiGraphicsExtractor g, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) return;
		int r = Math.min(radius, Math.min(width / 2, height / 2));
		if (r <= 1) {
			g.fill(x, y, x + width, y + height, color);
			return;
		}
		g.fill(x + r, y, x + width - r, y + height, color);
		g.fill(x, y + r, x + r, y + height - r, color);
		g.fill(x + width - r, y + r, x + width, y + height - r, color);
		for (int i = 0; i < r; i++) {
			int dx = (int) Math.floor(r - Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
			g.fill(x + dx, y + i, x + r, y + i + 1, color);
			g.fill(x + width - r, y + i, x + width - dx, y + i + 1, color);
			g.fill(x + dx, y + height - i - 1, x + r, y + height - i, color);
			g.fill(x + width - r, y + height - i - 1, x + width - dx, y + height - i, color);
		}
	}

	public static void drawRoundedOutline(GuiGraphicsExtractor g, int x, int y, int width, int height, int radius, int color) {
		if (width <= 2 || height <= 2) return;
		int r = Math.min(radius, Math.min(width / 2, height / 2));
		g.horizontalLine(x + r, x + width - r - 1, y, color);
		g.horizontalLine(x + r, x + width - r - 1, y + height - 1, color);
		g.verticalLine(x, y + r, y + height - r - 1, color);
		g.verticalLine(x + width - 1, y + r, y + height - r - 1, color);
		for (int i = 0; i < r; i++) {
			int dx = (int) Math.floor(r - Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
			g.fill(x + dx, y + i, x + dx + 1, y + i + 1, color);
			g.fill(x + width - dx - 1, y + i, x + width - dx, y + i + 1, color);
			g.fill(x + dx, y + height - i - 1, x + dx + 1, y + height - i, color);
			g.fill(x + width - dx - 1, y + height - i - 1, x + width - dx, y + height - i, color);
		}
	}

	public static void drawGlowPanel(GuiGraphicsExtractor g, int x, int y, int width, int height, int radius, int bgColor, int borderColor, int glowColor, boolean glow) {
		if (glow) {
			for (int layer = 3; layer >= 1; layer--) {
				int a = (int) (((glowColor >>> 24) & 0xFF) * (0.18f / layer));
				drawRoundedRect(g, x - layer * 2, y - layer * 2, width + layer * 4, height + layer * 4, radius + layer, withAlpha(glowColor, a));
			}
		}
		drawRoundedRect(g, x, y, width, height, radius, bgColor);
		drawRoundedOutline(g, x, y, width, height, radius, borderColor);
	}

	public static void drawCrescentLogo(GuiGraphicsExtractor g, int cx, int cy, int r, int accentColor, int cutColor) {
		for (int dy = -r; dy <= r; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				int d2 = dx * dx + dy * dy;
				int cutDx = dx - r / 3;
				int cutDy = dy + r / 6;
				int cut2 = cutDx * cutDx + cutDy * cutDy;
				if (d2 <= r * r && cut2 >= (int) (r * r * 0.62)) {
					g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, accentColor);
				}
			}
		}
	}

	public static boolean isHovered(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
	}
}
