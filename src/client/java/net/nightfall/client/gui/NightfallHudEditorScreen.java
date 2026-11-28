package net.nightfall.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.hud.HudManager;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;

public class NightfallHudEditorScreen extends Screen {
	private final Screen parent;
	private HudManager.HudWidget dragging;
	private int dragOffsetX, dragOffsetY;

	public NightfallHudEditorScreen(Screen parent) {
		super(Component.literal("NIGHTFALL HUD Editor"));
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x55040308);
		NightfallClient client = NightfallClient.getInstance();
		ThemeManager.ThemePreset theme = client.getThemeManager().getActiveTheme();

		client.getHudManager().render(g);

		// Draw draggable handles around each HUD widget
		for (HudManager.HudWidget w : client.getHudManager().getWidgets().values()) {
			int wx = w.x < 0 ? this.width - w.width - 8 : w.x;
			int wy = w.y;
			int outlineColor = w.visible ? theme.cyanAccent() : 0xFF71717A;
			RenderUtils.drawRoundedOutline(g, wx - 2, wy - 2, w.width + 4, w.height + 4, 4, outlineColor);
			g.text(this.font, w.label + (w.visible ? "" : " (Hidden)"), wx, Math.max(2, wy - 10), outlineColor, false);
		}

		// Bottom toolbar
		int barW = 280;
		int barX = (this.width - barW) / 2;
		int barY = this.height - 34;
		RenderUtils.drawRoundedRect(g, barX, barY, barW, 24, 6, theme.panel());
		RenderUtils.drawRoundedOutline(g, barX, barY, barW, 24, 6, theme.accent());
		g.centeredText(this.font, "Drag to move  |  Right-click toggle  |  Done", this.width / 2, barY + 8, theme.textPrimary());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		NightfallClient client = NightfallClient.getInstance();
		for (HudManager.HudWidget w : client.getHudManager().getWidgets().values()) {
			int wx = w.x < 0 ? this.width - w.width - 8 : w.x;
			if (RenderUtils.isHovered(mouseX, mouseY, wx - 2, w.y - 2, w.width + 4, w.height + 4)) {
				if (event.button() == 1) {
					w.visible = !w.visible;
					return true;
				}
				if (w.x < 0) w.x = wx;
				dragging = w;
				dragOffsetX = (int) mouseX - w.x;
				dragOffsetY = (int) mouseY - w.y;
				return true;
			}
		}

		int barW = 280;
		int barX = (this.width - barW) / 2;
		int barY = this.height - 34;
		if (RenderUtils.isHovered(mouseX, mouseY, barX, barY, barW, 24)) {
			this.onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragging.x = Math.max(4, Math.min(this.width - dragging.width - 4, (int) event.x() - dragOffsetX));
			dragging.y = Math.max(4, Math.min(this.height - dragging.height - 4, (int) event.y() - dragOffsetY));
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		NightfallClient.getInstance().getConfigManager().saveClientSettings();
		this.minecraft.setScreenAndShow(parent);
	}
}
