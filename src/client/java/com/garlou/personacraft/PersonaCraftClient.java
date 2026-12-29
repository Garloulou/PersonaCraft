package com.garlou.personacraft;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraftClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("personacraft-client");

	@Override
	public void onInitializeClient() {
		LOGGER.info("PersonaCraftClient initialized (Lane A - UI & Client)");
	}
}
