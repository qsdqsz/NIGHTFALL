package net.nightfall.client.config;

public final class NightfallSettingsState {
	// General
	public boolean smoothFps = true;
	public boolean betterClouds = true;
	public boolean dynamicLights = false;
	public boolean autoSaveConfig = true;
	public boolean rawInputMouse = false;
	public String chatStyle = "Nightfall";

	// Performance
	public boolean lazyChunkUpdates = true;
	public boolean reduceParticleSpam = false;
	public int maxParticlesPerTick = 1200;
	public boolean entityCullingHint = true;
	public boolean fastMenuBlur = true;
	public int unfocusedFpsLimit = 30;

	// Graphics
	public String particlesMode = "All"; // All, Decreased, Minimal
	public float guiScaleMultiplier = 1.0f;
	public boolean animationsEnabled = true;
	public float animationSpeed = 1.0f;
	public boolean purpleGlow = true;
	public String fontStyle = "Modern Sans";

	// Crosshair Editor
	public boolean customCrosshair = false;
	public String crosshairShape = "Cross"; // Cross, Dot, Circle, T-Shape
	public int crosshairSize = 5;
	public int crosshairGap = 2;
	public int crosshairThickness = 1;
	public int crosshairColor = 0xFFC77DFF;
	public boolean crosshairOutline = true;

	// HUD & Notifications
	public boolean hudEnabled = true;
	public boolean showWatermark = true;
	public boolean showModuleList = true;
	public boolean showFps = true;
	public boolean showCoords = true;
	public boolean showCps = true;
	public boolean showPing = true;
	public boolean showKeystrokes = true;
	public boolean showTargetHud = true;
	public boolean showNowPlaying = true;
	public boolean notificationsEnabled = true;
	public boolean hideModuleStatusTags = false;

	// Music Settings
	public float musicVolume = 0.72f;
	public boolean musicPauseGameMusic = true;
	public boolean musicShowOverlayToast = true;

	// Customization (Client Looks)
	public int customAccentColor = 0; // 0 = use theme preset accent
	public float panelOpacity = 0.94f;
	public int cornerRadius = 8;
	public float glowIntensity = 1.0f;
	public boolean rainbowAccent = false;
	public String arrayListStyle = "Right Tick"; // Right Tick, Left Tick, Glow Box, Clean
	public String watermarkText = "NIGHTFALL";

	// Active profile & theme
	public String activeThemeId = "nightfall_midnight";
	public String activeProfile = "default";

	public void resetToDefaults() {
		smoothFps = true;
		betterClouds = true;
		dynamicLights = false;
		autoSaveConfig = true;
		rawInputMouse = false;
		chatStyle = "Nightfall";
		lazyChunkUpdates = true;
		reduceParticleSpam = false;
		maxParticlesPerTick = 1200;
		entityCullingHint = true;
		fastMenuBlur = true;
		unfocusedFpsLimit = 30;
		particlesMode = "All";
		guiScaleMultiplier = 1.0f;
		animationsEnabled = true;
		animationSpeed = 1.0f;
		purpleGlow = true;
		fontStyle = "Modern Sans";
		customCrosshair = false;
		crosshairShape = "Cross";
		crosshairSize = 5;
		crosshairGap = 2;
		crosshairThickness = 1;
		crosshairColor = 0xFFC77DFF;
		crosshairOutline = true;
		hudEnabled = true;
		showWatermark = true;
		showModuleList = true;
		showFps = true;
		showCoords = true;
		showCps = true;
		showPing = true;
		showKeystrokes = true;
		showTargetHud = true;
		showNowPlaying = true;
		notificationsEnabled = true;
		hideModuleStatusTags = false;
		musicVolume = 0.72f;
		musicPauseGameMusic = true;
		musicShowOverlayToast = true;
		customAccentColor = 0;
		panelOpacity = 0.94f;
		cornerRadius = 8;
		glowIntensity = 1.0f;
		rainbowAccent = false;
		arrayListStyle = "Right Tick";
		watermarkText = "NIGHTFALL";
		activeThemeId = "nightfall_midnight";
	}
}
