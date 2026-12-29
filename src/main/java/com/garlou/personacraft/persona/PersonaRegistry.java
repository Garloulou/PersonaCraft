package com.garlou.personacraft.persona;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of base Personas available in PersonaCraft.
 */
public final class PersonaRegistry {
	private static final Map<String, Persona> PERSONAS = new LinkedHashMap<>();

	static {
		register("arsene", "Arsène", Arcana.FOOL, 1, 120, 60, List.of("eiha", "cleave", "agi"));
		register("pixie", "Pixie", Arcana.LOVERS, 2, 95, 75, List.of("zio", "dia", "garu"));
		register("jack_frost", "Jack Frost", Arcana.MAGICIAN, 4, 110, 80, List.of("bufu", "cleave", "dia"));
		register("orpheus", "Orpheus", Arcana.FOOL, 3, 115, 70, List.of("agi", "dia", "garu"));
		register("izanagi", "Izanagi", Arcana.FOOL, 5, 135, 70, List.of("zio", "cleave", "kouha"));
		register("johanna", "Johanna", Arcana.PRIESTESS, 12, 165, 110, List.of("freila", "diarama", "cleave"));
		register("milady", "Milady", Arcana.EMPRESS, 14, 155, 125, List.of("psio", "agi", "eiha"));
		register("alice", "Alice", Arcana.DEATH, 25, 210, 180, List.of("maeiga", "eiha", "megido"));
		register("yoshitsune", "Yoshitsune", Arcana.TOWER, 35, 270, 160, List.of("cleave", "zio", "salvation"));
		register("satanael", "Satanael", Arcana.FOOL, 50, 320, 220, List.of("eiha", "megido", "maragion", "kouha"));
	}

	private PersonaRegistry() {
	}

	private static void register(
		String id,
		String name,
		Arcana arcana,
		int level,
		int maxHp,
		int maxSp,
		List<String> skillIds
	) {
		List<Skill> skills = skillIds.stream()
			.map(skillId -> SkillRegistry.get(skillId)
				.orElseThrow(() -> new IllegalStateException("Unknown skill id: " + skillId)))
			.toList();
		PERSONAS.put(id, new Persona(id, name, arcana, level, maxHp, maxSp, skills));
	}

	public static Optional<Persona> get(String id) {
		return Optional.ofNullable(PERSONAS.get(id));
	}

	public static Collection<Persona> all() {
		return Collections.unmodifiableCollection(PERSONAS.values());
	}

	public static Persona defaultPersona() {
		return PERSONAS.get("arsene");
	}
}
