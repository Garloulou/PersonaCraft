package com.garlou.personacraft.persona;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** SOURCE UNIQUE du contenu : skills, doubles et fusions. Tout le reste du mod lit ces tables. */
public final class Personas {
	public static final int MAX_LEVEL = 30;
	public static final String STARTER = "vesper";

	public record Fusion(String first, String second, String result, int minLevel, int xpLevels) {
	}

	private static final Map<String, Skill> SKILLS = new LinkedHashMap<>();
	private static final Map<String, Persona> PERSONAS = new LinkedHashMap<>();

	static {
		//    id           élément          coût  puiss. recharge zone
		skill("slash",     Element.PHYSICAL, 4,   8,     20, false);
		skill("ember",     Element.FIRE,     5,   8,     25, false);
		skill("wildfire",  Element.FIRE,     12,  8,     60, true);
		skill("frostbite", Element.ICE,      5,   8,     25, false);
		skill("hoarfrost", Element.ICE,      12,  8,     60, true);
		skill("umbra",     Element.SHADOW,   5,   9,     25, false);
		skill("nightfall", Element.SHADOW,   13,  9,     60, true);
		skill("radiance",  Element.LIGHT,    7,   10,    30, false);
		skill("mend",      Element.SUPPORT,  8,   6,     60, false);
		skill("cataclysm", Element.ALMIGHTY, 22,  15,    100, true);

		persona("vesper", Map.of(Element.ICE, Affinity.WEAK, Element.SHADOW, Affinity.RESIST),
			"slash", 1, "ember", 1, "umbra", 3, "nightfall", 8);
		persona("rimeling", Map.of(Element.FIRE, Affinity.WEAK, Element.ICE, Affinity.BLOCK),
			"frostbite", 1, "mend", 1, "radiance", 3, "hoarfrost", 6);
		persona("cinderbell", Map.of(Element.ICE, Affinity.WEAK, Element.FIRE, Affinity.BLOCK),
			"ember", 1, "slash", 1, "wildfire", 4, "umbra", 6);
		persona("slagling", Map.of(Element.LIGHT, Affinity.WEAK, Element.FIRE, Affinity.RESIST,
				Element.ICE, Affinity.RESIST, Element.SHADOW, Affinity.BLOCK),
			"wildfire", 1, "hoarfrost", 1, "nightfall", 4, "cataclysm", 10);
	}

	public static final List<Fusion> FUSIONS = List.of(
		new Fusion("rimeling", "cinderbell", "slagling", 4, 8)
	);

	private Personas() {
	}

	private static void skill(String id, Element element, int cost, float power, int cooldown, boolean area) {
		SKILLS.put(id, new Skill(id, element, cost, power, cooldown, area));
	}

	private static void persona(String id, Map<Element, Affinity> affinities, Object... learnset) {
		Persona.Learned[] skills = new Persona.Learned[learnset.length / 2];
		for (int i = 0; i < skills.length; i++) {
			Skill skill = SKILLS.get((String) learnset[i * 2]);
			if (skill == null) {
				throw new IllegalStateException("Skill inconnu : " + learnset[i * 2]);
			}
			skills[i] = new Persona.Learned(skill, (Integer) learnset[i * 2 + 1]);
		}
		PERSONAS.put(id, new Persona(id, Arrays.asList(skills), affinities));
	}

	public static Persona get(String id) {
		return PERSONAS.get(id);
	}

	public static Skill skill(String id) {
		return SKILLS.get(id);
	}

	public static Collection<Persona> all() {
		return PERSONAS.values();
	}
}
