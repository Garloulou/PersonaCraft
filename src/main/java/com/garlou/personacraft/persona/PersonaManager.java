package com.garlou.personacraft.persona;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side manager for player Persona states and HUD synchronization.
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
