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
		}
	}

	public static void tickServer(MinecraftServer server) {
		PersonaSavedData savedData = PersonaSavedData.get(server);
		long gameTime = server.overworld().getGameTime();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerPersonaState state = savedData.getOrCreate(player.getUUID());
			if (state.tick(gameTime)) {
				savedData.setDirty();
				syncToClient(player);
			}
		}
	}
}
