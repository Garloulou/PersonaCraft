package com.garlou.personacraft.persona;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Velvet Room two-Persona fusion recipes (order-independent).
 */
public final class PersonaFusionRegistry {
	public record FusionRecipe(String firstId, String secondId, String resultId) {
	}

	private static final Map<String, FusionRecipe> RECIPES = new LinkedHashMap<>();

	static {
		add("arsene", "pixie", "jack_frost");
		add("pixie", "jack_frost", "orpheus");
		add("arsene", "jack_frost", "izanagi");
		add("orpheus", "izanagi", "johanna");
		add("izanagi", "johanna", "milady");
		add("johanna", "milady", "satanael");
		add("milady", "satanael", "alice");
		add("johanna", "alice", "yoshitsune");
	}

	private PersonaFusionRegistry() {
	}

	private static void add(String a, String b, String result) {
		RECIPES.put(key(a, b), new FusionRecipe(a, b, result));
	}

	private static String key(String a, String b) {
		return a.compareTo(b) <= 0 ? a + "+" + b : b + "+" + a;
	}

	public static Optional<Persona> fuse(String firstId, String secondId) {
		if (firstId == null || secondId == null || firstId.equals(secondId)) {
			return Optional.empty();
		}
		FusionRecipe recipe = RECIPES.get(key(firstId, secondId));
		if (recipe == null) {
			return Optional.empty();
		}
		return PersonaRegistry.get(recipe.resultId());
	}

	public static Iterable<FusionRecipe> allRecipes() {
		return RECIPES.values();
	}
}
