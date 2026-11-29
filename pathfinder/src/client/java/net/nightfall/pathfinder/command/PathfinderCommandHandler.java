package net.nightfall.pathfinder.command;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.nightfall.pathfinder.algo.GridPos;
import net.nightfall.pathfinder.bot.PathExecutor;
import net.nightfall.pathfinder.bot.PathfinderConfig;

import java.util.Locale;

public final class PathfinderCommandHandler {
	private final PathfinderConfig config;
	private final PathExecutor executor;

	public PathfinderCommandHandler(PathfinderConfig config, PathExecutor executor) {
		this.config = config;
		this.executor = executor;
	}

	public boolean allowSendChat(String rawMessage) {
		boolean standaloneHelp = !FabricLoader.getInstance().isModLoaded("nightfall");
		if (!PathfinderCommand.isPathfinderMessage(rawMessage, config.prefix, config.altPrefix, standaloneHelp)) {
			return true;
		}
		PathfinderCommand.ParsedCommand cmd = PathfinderCommand.parse(rawMessage, config.prefix, config.altPrefix);
		execute(Minecraft.getInstance(), cmd);
		return false;
	}

	private void execute(Minecraft mc, PathfinderCommand.ParsedCommand cmd) {
		switch (cmd.action()) {
			case HELP -> PathExecutor.chat(mc,
				"Commands (" + config.prefix + " or " + config.altPrefix + ", also .b <cmd>): "
					+ "goto <x y z | x z>, mine <block>, follow <player|mob>, tunnel [len], farm, explore, "
					+ "waypoint <add|goto|remove|list> [name], set <sprint|break|parkour|render|prefix> <val>, pause, resume, stop, status");
			case GOTO -> handleGoto(mc, cmd.args());
			case MINE -> {
				if (cmd.args().length < 1) {
					PathExecutor.chat(mc, "Usage: .mine <block_name> (e.g. .mine diamond_ore)");
				} else {
					executor.startMine(mc, String.join("_", cmd.args()));
				}
			}
			case FOLLOW -> {
				String target = cmd.args().length == 0 ? "player" : String.join(" ", cmd.args());
				executor.startFollow(mc, target);
			}
			case TUNNEL -> {
				int len = -1;
				if (cmd.args().length >= 1) {
					try {
						len = Integer.parseInt(cmd.args()[0]);
					} catch (NumberFormatException ignored) {}
				}
				executor.startTunnel(mc, len);
			}
			case FARM -> executor.startFarm(mc);
			case EXPLORE -> executor.startExplore(mc);
			case WAYPOINT -> handleWaypoint(mc, cmd.args());
			case SET -> {
				if (cmd.args().length == 0) {
					PathExecutor.chat(mc, String.format(Locale.ROOT,
						"Settings: prefix=%s alt=%s sprint=%s break=%s parkour=%s render=%s hud=%s maxFall=%d",
						config.prefix, config.altPrefix, config.allowSprint, config.allowBreak,
						config.allowParkour, config.renderPath, config.showHud, config.maxFallDistance));
				} else if (cmd.args().length >= 2) {
					PathExecutor.chat(mc, config.setOption(cmd.args()[0], cmd.args()[1]));
				} else {
					PathExecutor.chat(mc, "Usage: .set <option> <value>");
				}
			}
			case PAUSE -> executor.pause(mc);
			case RESUME -> executor.resume(mc);
			case STOP -> executor.stop(mc, true);
			case STATUS -> PathExecutor.chat(mc, "Status: " + executor.getStatusLine());
			default -> PathExecutor.chat(mc, "Unknown pathfinder command '" + cmd.rawVerb() + "'. Type .b help");
		}
	}

	private void handleGoto(Minecraft mc, String[] args) {
		if (args.length == 1 && config.waypoints.containsKey(args[0])) {
			GridPos wp = config.waypoints.get(args[0]);
			executor.startGoto(mc, wp.x(), wp.y(), wp.z());
			return;
		}
		if (args.length == 2) {
			try {
				int x = parseRelativeCoord(args[0], mc.player != null ? mc.player.blockPosition().getX() : 0);
				int z = parseRelativeCoord(args[1], mc.player != null ? mc.player.blockPosition().getZ() : 0);
				executor.startGotoXZ(mc, x, z);
			} catch (NumberFormatException e) {
				PathExecutor.chat(mc, "Usage: .goto <x> <y> <z> or .goto <x> <z>");
			}
			return;
		}
		if (args.length >= 3) {
			try {
				int bx = mc.player != null ? mc.player.blockPosition().getX() : 0;
				int by = mc.player != null ? mc.player.blockPosition().getY() : 64;
				int bz = mc.player != null ? mc.player.blockPosition().getZ() : 0;
				int x = parseRelativeCoord(args[0], bx);
				int y = parseRelativeCoord(args[1], by);
				int z = parseRelativeCoord(args[2], bz);
				executor.startGoto(mc, x, y, z);
			} catch (NumberFormatException e) {
				PathExecutor.chat(mc, "Usage: .goto <x> <y> <z>");
			}
			return;
		}
		PathExecutor.chat(mc, "Usage: .goto <x> <y> <z> | .goto <x> <z> | .goto <waypoint>");
	}

	private void handleWaypoint(Minecraft mc, String[] args) {
		if (args.length == 0 || "list".equalsIgnoreCase(args[0])) {
			if (config.waypoints.isEmpty()) {
				PathExecutor.chat(mc, "No waypoints saved. Use .waypoint add <name>");
			} else {
				StringBuilder sb = new StringBuilder("Waypoints: ");
				config.waypoints.forEach((name, pos) -> sb.append(name).append(" (").append(pos).append("), "));
				PathExecutor.chat(mc, sb.substring(0, sb.length() - 2));
			}
			return;
		}
		String sub = args[0].toLowerCase(Locale.ROOT);
		if ("add".equals(sub) && args.length >= 2 && mc.player != null) {
			GridPos pos = new GridPos(mc.player.blockPosition().getX(), mc.player.blockPosition().getY(), mc.player.blockPosition().getZ());
			config.waypoints.put(args[1], pos);
			config.save();
			PathExecutor.chat(mc, "Saved waypoint '" + args[1] + "' at " + pos);
		} else if (("goto".equals(sub) || "go".equals(sub)) && args.length >= 2) {
			GridPos pos = config.waypoints.get(args[1]);
			if (pos == null) PathExecutor.chat(mc, "Waypoint not found: " + args[1]);
			else executor.startGoto(mc, pos.x(), pos.y(), pos.z());
		} else if (("remove".equals(sub) || "del".equals(sub)) && args.length >= 2) {
			GridPos removed = config.waypoints.remove(args[1]);
			config.save();
			PathExecutor.chat(mc, removed != null ? "Removed waypoint '" + args[1] + "'." : "Waypoint not found: " + args[1]);
		} else {
			PathExecutor.chat(mc, "Usage: .waypoint <add|goto|remove|list> [name]");
		}
	}

	private static int parseRelativeCoord(String token, int base) {
		if (token.startsWith("~")) {
			String rest = token.substring(1).trim();
			return rest.isEmpty() ? base : base + Integer.parseInt(rest);
		}
		return Integer.parseInt(token);
	}
}
