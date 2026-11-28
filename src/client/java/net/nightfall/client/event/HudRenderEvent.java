package net.nightfall.client.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class HudRenderEvent extends Event {
	private final GuiGraphicsExtractor graphics;
	private final DeltaTracker deltaTracker;

	public HudRenderEvent(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		this.graphics = graphics;
		this.deltaTracker = deltaTracker;
	}

	public GuiGraphicsExtractor getGraphics() {
		return graphics;
	}

	public DeltaTracker getDeltaTracker() {
		return deltaTracker;
	}
}
