package com.garlou.personacraft;

import com.garlou.personacraft.combat.ShadowEncounterManager;
import com.garlou.personacraft.command.PersonaCommand;
import com.garlou.personacraft.entity.ShadowEntity;
import com.garlou.personacraft.entity.ShadowLootHandler;
import com.garlou.personacraft.entity.ShadowRegistry;
import com.garlou.personacraft.item.PersonaMaskRegistry;
import com.garlou.personacraft.persona.HudSnapshotPayload;
import com.garlou.personacraft.persona.PersonaActionPayload;
import com.garlou.personacraft.persona.PersonaItems;
import com.garlou.personacraft.persona.PersonaManagePayload;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.SkillCutInPayload;
import com.garlou.personacraft.persona.ToastPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraft implements ModInitializer {
	public static final String MOD_ID = "personacraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Network payloads
		PayloadTypeRegistry.playS2C().register(HudSnapshotPayload.TYPE, HudSnapshotPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ToastPayload.TYPE, ToastPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SkillCutInPayload.TYPE, SkillCutInPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(PersonaActionPayload.TYPE, PersonaActionPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(PersonaManagePayload.TYPE, PersonaManagePayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(PersonaActionPayload.TYPE, (payload, context) ->
			context.server().execute(() -> PersonaManager.handleAction(context.player(), payload))
		);
		ServerPlayNetworking.registerGlobalReceiver(PersonaManagePayload.TYPE, (payload, context) ->
			context.server().execute(() -> PersonaManager.handleManage(context.player(), payload))
		);

		// Shadow entities (must run before attribute registration)
		ShadowRegistry.register();
		FabricDefaultAttributeRegistry.register(ShadowRegistry.SHADOW_BERITH, ShadowEntity.createBaseAttributes());
		FabricDefaultAttributeRegistry.register(ShadowRegistry.SHADOW_AIGLE,  ShadowEntity.createBaseAttributes());
		FabricDefaultAttributeRegistry.register(ShadowRegistry.SHADOW_BLACK,  ShadowEntity.createBaseAttributes());
		ShadowLootHandler.register();

		// Items
		PersonaItems.register();
		PersonaMaskRegistry.register();

		// World/combat
		ShadowEncounterManager.register();
		PersonaCommand.register();

		ServerTickEvents.END_SERVER_TICK.register(PersonaManager::tickServer);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			PersonaManager.syncToClient(handler.getPlayer())
		);

		LOGGER.info("PersonaCraft initialized (Lane B - Core & Gameplay)");
	}
}
