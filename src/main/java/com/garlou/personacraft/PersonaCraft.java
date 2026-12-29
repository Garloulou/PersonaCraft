package com.garlou.personacraft;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraft implements ModInitializer {
	public static final String MOD_ID = "personacraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("PersonaCraft initialized (Lane B - Core & Gameplay)");
	}
}
