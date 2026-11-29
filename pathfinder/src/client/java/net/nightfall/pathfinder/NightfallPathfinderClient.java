package net.nightfall.pathfinder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.nightfall.pathfinder.bot.PathExecutor;
import net.nightfall.pathfinder.bot.PathfinderConfig;
import net.nightfall.pathfinder.command.PathfinderCommandHandler;

public class NightfallPathfinderClient implements ClientModInitializer {
	private static NightfallPathfinderClient instance;

	private PathfinderConfig config;
	private PathExecutor executor;
	private PathfinderCommandHandler commandHandler;

	@Override
	public void onInitializeClient() {
		instance = this;
		this.config = new PathfinderConfig();
		this.executor = new PathExecutor(config);
		this.commandHandler = new PathfinderCommandHandler(config, executor);

		ClientSendMessageEvents.ALLOW_CHAT.register(commandHandler::allowSendChat);

		ClientTickEvents.END_CLIENT_TICK.register(executor::tick);

		LevelRenderEvents.BEFORE_GIZMOS.register(ctx -> executor.renderWorldGizmos(Minecraft.getInstance()));

		HudElementRegistry.addLast(NightfallPathfinderMod.id("pathfinder_hud"), (graphics, deltaTracker) -> {
			if (!config.showHud || !executor.isActive()) return;
			Minecraft mc = Minecraft.getInstance();
			String text = "Pathfinder: " + executor.getStatusLine();
			int w = mc.font.width(text) + 16;
			int x = (graphics.guiWidth() - w) / 2;
			int y = 8;
			graphics.fill(x, y, x + w, y + 16, 0xCC110B20);
			graphics.fill(x, y, x + 2, y + 16, executor.isPaused() ? 0xFFFACC15 : 0xFF38BDF8);
			graphics.text(mc.font, text, x + 8, y + 4, 0xFFF5F3FF, false);
		});

		NightfallPathfinderMod.LOGGER.info("NIGHTFALL Pathfinder Client initialized (prefixes: '{}' and '{}', try .b help)",
			config.prefix, config.altPrefix);
	}

	public static NightfallPathfinderClient getInstance() {
		return instance;
	}

	public PathfinderConfig getConfig() {
		return config;
	}

	public PathExecutor getExecutor() {
		return executor;
	}
}
