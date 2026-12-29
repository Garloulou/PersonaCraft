package com.garlou.personacraft.persona;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * World-level SavedData persisting player Persona states across restarts.
 */
public final class PersonaSavedData extends SavedData {
	private static final String DATA_NAME = "personacraft_personas";
	private static final SavedData.Factory<PersonaSavedData> FACTORY = new SavedData.Factory<>(
		PersonaSavedData::new,
		PersonaSavedData::load,
		null
	);

	private final Map<UUID, PlayerPersonaState> states = new ConcurrentHashMap<>();

	public PersonaSavedData() {
	}

	public static PersonaSavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
	}

	public PlayerPersonaState getOrCreate(UUID playerId) {
		return states.computeIfAbsent(playerId, id -> {
			setDirty();
			return new PlayerPersonaState(PersonaRegistry.defaultPersona());
		});
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag playersTag = new CompoundTag();
		for (Map.Entry<UUID, PlayerPersonaState> entry : states.entrySet()) {
			playersTag.put(entry.getKey().toString(), entry.getValue().saveToNbt());
		}
		tag.put("players", playersTag);
		return tag;
	}

	private static PersonaSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
		PersonaSavedData data = new PersonaSavedData();
		CompoundTag playersTag = tag.getCompound("players");
		for (String key : playersTag.getAllKeys()) {
			try {
				UUID uuid = UUID.fromString(key);
				PlayerPersonaState state = PlayerPersonaState.loadFromNbt(playersTag.getCompound(key));
				data.states.put(uuid, state);
			} catch (IllegalArgumentException ignored) {
			}
		}
		return data;
	}
}
