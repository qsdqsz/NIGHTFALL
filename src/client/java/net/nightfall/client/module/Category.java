package net.nightfall.client.module;

public enum Category {
	COMBAT("Combat", "Auto-combat, aiming, crystal & defense modules"),
	MOVEMENT("Movement", "Speed, flight, traversal & movement helpers"),
	RENDER("Render", "ESP, overlays, camera, lighting & visual utilities"),
	PLAYER("Player", "Inventory, eating, mining & automation helpers"),
	WORLD("World", "Building, mining, scanning & world utilities"),
	HUD("HUD", "On-screen telemetry, keystrokes & customizable overlays"),
	MISC("Misc", "Music player, profiles, commands, themes & utilities");

	private final String displayName;
	private final String description;

	Category(String displayName, String description) {
		this.displayName = displayName;
		this.description = description;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getDescription() {
		return description;
	}
}
