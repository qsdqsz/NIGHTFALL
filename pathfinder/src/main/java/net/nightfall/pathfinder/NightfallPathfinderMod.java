package net.nightfall.pathfinder;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NightfallPathfinderMod implements ModInitializer {
	public static final String MOD_ID = "nightfall_pathfinder";
	public static final String MOD_NAME = "NIGHTFALL Pathfinder";
	public static final String MOD_VERSION = "1.0.0";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("{} {} initialized.", MOD_NAME, MOD_VERSION);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
