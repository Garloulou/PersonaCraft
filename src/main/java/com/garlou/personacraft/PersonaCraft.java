package com.garlou.personacraft;

import com.garlou.personacraft.command.PersonaCommand;
import com.garlou.personacraft.persona.HudSnapshotPayload;
import com.garlou.personacraft.persona.PersonaManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraft implements ModInitializer {
	public static final String MOD_ID = "personacraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(HudSnapshotPayload.TYPE, HudSnapshotPayload.STREAM_CODEC);
		PersonaCommand.register();

		ServerTickEvents.END_SERVER_TICK.register(PersonaManager::tickServer);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			PersonaManager.syncToClient(handler.getPlayer())
		);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			PersonaManager.remove(handler.getPlayer().getUUID())
		);

		LOGGER.info("PersonaCraft initialized (Lane B - Core & Gameplay)");
	}
}
