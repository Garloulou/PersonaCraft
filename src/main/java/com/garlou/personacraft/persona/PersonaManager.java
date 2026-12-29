package com.garlou.personacraft.persona;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Central server-side manager for player Persona states, persistence, HUD sync, and C2S actions.
 */
public final class PersonaManager {
	private PersonaManager() {
	}

	public static PlayerPersonaState getOrCreate(ServerPlayer player) {
		return PersonaSavedData.get(player.server).getOrCreate(player.getUUID());
	}

	public static void markDirty(ServerPlayer player) {
		PersonaSavedData.get(player.server).setDirty();
	}

	public static void syncToClient(ServerPlayer player) {
		PlayerPersonaState state = getOrCreate(player);
		ServerPlayNetworking.send(player, new HudSnapshotPayload(state.toHudSnapshot()));
	}

	public static void sendToast(ServerPlayer player, String title, String subtitle, int accentColor) {
		ServerPlayNetworking.send(player, new ToastPayload(title, subtitle, accentColor));
	}

	public static void sendCutIn(ServerPlayer player, PersonaData persona, SkillData skill) {
		ServerPlayNetworking.send(player, new SkillCutInPayload(persona, skill));
	}

	public static void handleAction(ServerPlayer player, PersonaActionPayload payload) {
		PlayerPersonaState state = getOrCreate(player);
		switch (payload.action()) {
			case CAST_SELECTED -> CombatEngine.castSelectedSkill(player);
			case CYCLE_SKILL -> {
				int delta = payload.arg() == 0 ? 1 : payload.arg();
				state.selectSkill(state.getSelectedSkillIndex() + delta);
				markDirty(player);
				syncToClient(player);
			}
			case SELECT_SKILL -> {
				state.selectSkill(payload.arg());
				markDirty(player);
				syncToClient(player);
			}
			case TOGGLE_SUMMON -> {
				state.setSummoned(!state.isSummoned());
				markDirty(player);
				syncToClient(player);
				if (state.isSummoned()) {
					sendToast(
						player,
						"SUMMONED!",
						state.getActivePersona().name() + " (" + state.getActivePersona().arcana() + ")",
						0xFF38BDF8
					);
				}
			}
			case RESTORE -> {
				state.restoreAll();
				markDirty(player);
				syncToClient(player);
				sendToast(player, "RESTORED!", "HP & SP au maximum", 0xFF4ADE80);
			}
			case ALL_OUT_ATTACK -> CombatEngine.performAllOutAttack(player);
			case AWAKEN -> {
				Persona current = state.getActivePersona();
				Persona evolved = PersonaEvolutionRegistry.getAwakenedForm(current.id()).orElse(null);
				if (evolved == null || state.getLevel() < PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL) {
					return;
				}
				state.equip(evolved);
				state.setSummoned(true);
				state.applyArcanaBurst(evolved.arcana());
				markDirty(player);
				syncToClient(player);
				sendToast(player, "SECOND AWAKENING!", current.name() + " -> " + evolved.name() + " !", 0xFFFACC15);
			}
		}
	}

	public static void handleManage(ServerPlayer player, PersonaManagePayload payload) {
		PlayerPersonaState state = getOrCreate(player);
		switch (payload.mode()) {
			case EQUIP -> {
				Persona persona = PersonaRegistry.get(payload.primaryId()).orElse(null);
				if (persona == null) {
					return;
				}
				state.equip(persona);
				markDirty(player);
				syncToClient(player);
				sendToast(
					player,
					"PERSONA EQUIPPED",
					persona.name() + " (" + persona.arcana() + " Lv." + persona.level() + ")",
					0xFFE63946
				);
			}
			case FUSE -> {
				Persona result = PersonaFusionRegistry.fuse(payload.primaryId(), payload.secondaryId()).orElse(null);
				if (result == null) {
					sendToast(player, "FUSION FAILED", payload.primaryId() + " + " + payload.secondaryId(), 0xFFEF4444);
					return;
				}
				state.equip(result);
				state.addXp(150);
				state.applyArcanaBurst(result.arcana());
				markDirty(player);
				syncToClient(player);
				sendToast(
					player,
					"VELVET FUSION!",
					result.name() + " (Lv." + state.getLevel() + ")",
					0xFF60A5FA
				);
			}
		}
	}

	public static void tickServer(MinecraftServer server) {
		PersonaSavedData savedData = PersonaSavedData.get(server);
		long gameTime = server.overworld().getGameTime();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerPersonaState state = savedData.getOrCreate(player.getUUID());
			ArcanaPassives.applyTick(player, state, gameTime);
			if (state.tick(gameTime)) {
				savedData.setDirty();
				syncToClient(player);
			}
		}
	}
}
