package com.garlou.personacraft.persona;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side manager for player Persona states, HUD synchronization, and C2S actions.
 */
public final class PersonaManager {
	private static final Map<UUID, PlayerPersonaState> STATES = new ConcurrentHashMap<>();

	private PersonaManager() {
	}

	public static PlayerPersonaState getOrCreate(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new PlayerPersonaState(PersonaRegistry.defaultPersona()));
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
				syncToClient(player);
			}
			case SELECT_SKILL -> {
				state.selectSkill(payload.arg());
				syncToClient(player);
			}
			case TOGGLE_SUMMON -> {
				state.setSummoned(!state.isSummoned());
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
				syncToClient(player);
				sendToast(player, "RESTORED!", "HP & SP au maximum", 0xFF4ADE80);
			}
		}
	}

	public static void tickServer(MinecraftServer server) {
		long gameTime = server.overworld().getGameTime();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerPersonaState state = getOrCreate(player);
			if (state.tick(gameTime)) {
				syncToClient(player);
			}
		}
	}

	public static void remove(UUID playerId) {
		STATES.remove(playerId);
	}
}
