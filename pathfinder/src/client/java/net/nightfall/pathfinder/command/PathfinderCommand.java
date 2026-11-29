package net.nightfall.pathfinder.command;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

public final class PathfinderCommand {
	public enum Action {
		HELP,
		GOTO,
		MINE,
		FOLLOW,
		TUNNEL,
		FARM,
		EXPLORE,
		WAYPOINT,
		SET,
		PAUSE,
		RESUME,
		STOP,
		STATUS,
		UNKNOWN
	}

	public record ParsedCommand(Action action, String[] args, String rawVerb) {}

	private static final Set<String> DIRECT_VERBS = Set.of(
		"b", "baritone", "path",
		"goto", "mine", "follow", "tunnel", "farm", "explore",
		"waypoint", "wp", "set", "pause", "resume", "stop", "cancel", "status"
	);

	private PathfinderCommand() {}

	public static boolean isPathfinderMessage(String rawMessage, String primaryPrefix, String altPrefix, boolean standaloneHelp) {
		if (rawMessage == null) return false;
		String trimmed = rawMessage.trim();
		String matchedPrefix = matchPrefix(trimmed, primaryPrefix, altPrefix);
		if (matchedPrefix == null) return false;

		String body = trimmed.substring(matchedPrefix.length()).trim();
		if (body.isEmpty()) return false;

		if (matchedPrefix.equals(altPrefix)) {
			return true;
		}

		String first = body.split("\\s+")[0].toLowerCase(Locale.ROOT);
		if (standaloneHelp && "help".equals(first)) {
			return true;
		}
		return DIRECT_VERBS.contains(first);
	}

	public static ParsedCommand parse(String rawMessage, String primaryPrefix, String altPrefix) {
		if (rawMessage == null) return new ParsedCommand(Action.UNKNOWN, new String[0], "");
		String trimmed = rawMessage.trim();
		String prefix = matchPrefix(trimmed, primaryPrefix, altPrefix);
		if (prefix == null) return new ParsedCommand(Action.UNKNOWN, new String[0], "");

		String body = trimmed.substring(prefix.length()).trim();
		if (body.isEmpty()) return new ParsedCommand(Action.HELP, new String[0], "");

		String[] tokens = body.split("\\s+");
		int offset = 0;
		String first = tokens[0].toLowerCase(Locale.ROOT);
		if (("b".equals(first) || "baritone".equals(first) || "path".equals(first)) && tokens.length >= 2) {
			offset = 1;
		} else if ("b".equals(first) || "baritone".equals(first) || "path".equals(first)) {
			return new ParsedCommand(Action.HELP, new String[0], first);
		}

		String verb = tokens[offset].toLowerCase(Locale.ROOT);
		String[] args = Arrays.copyOfRange(tokens, offset + 1, tokens.length);

		Action action = switch (verb) {
			case "help", "?" -> Action.HELP;
			case "goto", "go" -> Action.GOTO;
			case "mine", "m" -> Action.MINE;
			case "follow", "f" -> Action.FOLLOW;
			case "tunnel", "t" -> Action.TUNNEL;
			case "farm" -> Action.FARM;
			case "explore" -> Action.EXPLORE;
			case "waypoint", "wp" -> Action.WAYPOINT;
			case "set" -> Action.SET;
			case "pause" -> Action.PAUSE;
			case "resume" -> Action.RESUME;
			case "stop", "cancel" -> Action.STOP;
			case "status", "info" -> Action.STATUS;
			default -> Action.UNKNOWN;
		};
		return new ParsedCommand(action, args, verb);
	}

	private static String matchPrefix(String trimmed, String primaryPrefix, String altPrefix) {
		if (primaryPrefix != null && !primaryPrefix.isEmpty() && trimmed.startsWith(primaryPrefix)) {
			return primaryPrefix;
		}
		if (altPrefix != null && !altPrefix.isEmpty() && trimmed.startsWith(altPrefix)) {
			return altPrefix;
		}
		return null;
	}
}
