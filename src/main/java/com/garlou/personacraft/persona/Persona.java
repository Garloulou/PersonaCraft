package com.garlou.personacraft.persona;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/**
 * Un double. Son id sert partout : geo/&lt;id&gt;.json, textures, item mask_&lt;id&gt;, langue et, s'il existe, le mob du même nom.
 * Ses affinités valent pour le mob ET pour le joueur qui le porte.
 */
public record Persona(String id, List<Learned> skills, Map<Element, Affinity> affinities) {
	public record Learned(Skill skill, int level) {
	}

	public Component label() {
		return Component.translatable("persona.personacraft." + id);
	}

	public Affinity affinity(Element element) {
		return affinities.getOrDefault(element, Affinity.NORMAL);
	}
}
