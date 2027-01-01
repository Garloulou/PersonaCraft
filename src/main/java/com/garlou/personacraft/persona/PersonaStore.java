package com.garlou.personacraft.persona;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Sauvegarde par monde. Nom de fichier distinct de la v1, dont le format n'est pas repris. */
public final class PersonaStore extends SavedData {
	private static final Factory<PersonaStore> FACTORY = new Factory<>(PersonaStore::new, PersonaStore::load, null);
	private final Map<UUID, PlayerPersona> players = new HashMap<>();

	public static PersonaStore of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "personacraft_v2");
	}

	public PlayerPersona get(UUID id) {
		return players.computeIfAbsent(id, k -> new PlayerPersona());
	}

	public void reset(UUID id) {
		players.remove(id);
		setDirty();
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		players.forEach((id, state) -> tag.put(id.toString(), state.save()));
		return tag;
	}

	private static PersonaStore load(CompoundTag tag, HolderLookup.Provider registries) {
		PersonaStore store = new PersonaStore();
		for (String key : tag.getAllKeys()) {
			store.players.put(UUID.fromString(key), PlayerPersona.load(tag.getCompound(key)));
		}
		return store;
	}
}
