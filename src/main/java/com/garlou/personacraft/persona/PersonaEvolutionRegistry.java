package com.garlou.personacraft.persona;

import java.util.Map;
import java.util.Optional;

/**
 * Second-Awakening Persona evolution paths unlocked at level 10+.
 */
public final class PersonaEvolutionRegistry {
	public static final int AWAKENING_MIN_LEVEL = 10;

	private static final Map<String, String> EVOLUTIONS = Map.of(
		"arsene", "satanael",
		"orpheus", "izanagi",
		"johanna", "alice",
		"izanagi", "yoshitsune"
	);

	private PersonaEvolutionRegistry() {
	}

	public static Optional<Persona> getAwakenedForm(String currentId) {
		String targetId = EVOLUTIONS.get(currentId);
		if (targetId == null) {
			return Optional.empty();
		}
		return PersonaRegistry.get(targetId);
	}
}
