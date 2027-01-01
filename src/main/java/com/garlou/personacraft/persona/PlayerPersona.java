package com.garlou.personacraft.persona;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** État d'un joueur côté serveur. Les PV sont ceux de Minecraft : le mod n'ajoute que le Focus. */
public final class PlayerPersona {
	public static final class Progress {
		public int level = 1;
		public int xp;

		public int needed() {
			return 30 + level * 20;
		}
	}

	public final Map<String, Progress> owned = new LinkedHashMap<>();
	public String active = "";
	public int focus;
	public int selected;

	// Transitoire, jamais sauvegardé (en temps de jeu du serveur)
	public final Map<String, Long> cooldownEnd = new HashMap<>();
	public long encoreEnd;
	/** Empêche un second Grand Final tant que le premier n'a pas frappé. */
	public long finaleLock;
	public boolean finaleReady;
	public int actorId = -1;

	public boolean awakened() {
		return !active.isEmpty();
	}

	public Persona persona() {
		return Personas.get(active);
	}

	public Progress progress() {
		return owned.get(active);
	}

	public int maxFocus() {
		return awakened() ? 40 + 3 * (progress().level - 1) : 0;
	}

	/** @return true si le double est nouveau. */
	public boolean unlock(String id) {
		if (owned.containsKey(id)) {
			return false;
		}
		owned.put(id, new Progress());
		if (!awakened()) {
			active = id;
			focus = maxFocus();
		}
		return true;
	}

	public void equip(String id) {
		if (owned.containsKey(id)) {
			active = id;
			selected = 0;
			focus = Math.min(focus, maxFocus());
		}
	}

	public boolean knows(int index) {
		return awakened() && index >= 0 && index < persona().skills().size()
			&& persona().skills().get(index).level() <= progress().level;
	}

	public void addFocus(int amount) {
		focus = Math.clamp(focus + amount, 0, maxFocus());
	}

	/** @return le nombre de niveaux gagnés. */
	public int addXp(int amount) {
		Progress p = progress();
		int gained = 0;
		p.xp += amount;
		while (p.level < Personas.MAX_LEVEL && p.xp >= p.needed()) {
			p.xp -= p.needed();
			p.level++;
			gained++;
		}
		if (p.level >= Personas.MAX_LEVEL) {
			p.xp = 0;
		}
		if (gained > 0) {
			focus = maxFocus();
		}
		return gained;
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		CompoundTag ownedTag = new CompoundTag();
		owned.forEach((id, p) -> ownedTag.putIntArray(id, new int[]{p.level, p.xp}));
		tag.put("owned", ownedTag);
		tag.putString("active", active);
		tag.putInt("focus", focus);
		tag.putInt("selected", selected);
		return tag;
	}

	public static PlayerPersona load(CompoundTag tag) {
		PlayerPersona state = new PlayerPersona();
		CompoundTag ownedTag = tag.getCompound("owned");
		for (Persona persona : Personas.all()) {
			if (ownedTag.contains(persona.id(), Tag.TAG_INT_ARRAY)) {
				int[] data = ownedTag.getIntArray(persona.id());
				Progress p = new Progress();
				if (data.length == 2) {
					p.level = Math.clamp(data[0], 1, Personas.MAX_LEVEL);
					p.xp = Math.max(0, data[1]);
				}
				state.owned.put(persona.id(), p);
			}
		}
		String active = tag.getString("active");
		if (state.owned.containsKey(active)) {
			state.active = active;
		} else if (!state.owned.isEmpty()) {
			state.active = state.owned.keySet().iterator().next();
		}
		state.focus = Math.clamp(tag.getInt("focus"), 0, state.maxFocus());
		int selected = tag.getInt("selected");
		state.selected = state.knows(selected) ? selected : 0;
		return state;
	}
}
