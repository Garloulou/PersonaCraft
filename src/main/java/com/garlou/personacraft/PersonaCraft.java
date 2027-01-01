package com.garlou.personacraft;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.combat.ShadowBall;
import com.garlou.personacraft.command.PersonaCommand;
import com.garlou.personacraft.entity.ShadowMob;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.PlayerPersona;
import com.garlou.personacraft.registry.ModEffects;
import com.garlou.personacraft.registry.ModEntities;
import com.garlou.personacraft.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraft implements ModInitializer {
	public static final String MOD_ID = "personacraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModEffects.register();
		ModEntities.register();
		ModItems.register();
		Net.register();

		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> PersonaCommand.register(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(PersonaService::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CombatEngine.clear();
			ShadowBall.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			// Les durées et l'entité invoquée ne survivent pas à une reconnexion.
			PlayerPersona state = PersonaService.state(handler.player);
			state.cooldownEnd.clear();
			state.encoreEnd = 0;
			state.finaleLock = 0;
			state.finaleReady = false;
			state.actorId = -1;
			PersonaService.sync(handler.player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> PersonaService.sync(after));
		// Le crédit de mort couvre aussi les brûlures : un ennemi qui meurt du feu d'un skill rapporte bien son XP.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Enemy && entity.getKillCredit() instanceof ServerPlayer player) {
				PersonaService.addXp(player, entity instanceof ShadowMob shadow ? (shadow.isBoss() ? 120 : 30) : 8);
			}
		});
	}
}
