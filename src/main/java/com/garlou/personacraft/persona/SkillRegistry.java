package com.garlou.personacraft.persona;

import com.garlou.personacraft.contract.SkillData;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of all base Persona skills available in Lane B.
 */
public final class SkillRegistry {
	private static final Map<String, Skill> SKILLS = new LinkedHashMap<>();

	static {
		register(new Skill("cleave", "Cleave", Element.PHYSICAL, 4, 22));
		register(new Skill("agi", "Agi", Element.FIRE, 4, 24));
		register(new Skill("agilao", "Agilao", Element.FIRE, 8, 42));
		register(new Skill("maragion", "Maragion", Element.FIRE, 12, 48));
		register(new Skill("bufu", "Bufu", Element.ICE, 4, 24));
		register(new Skill("zio", "Zio", Element.ELECTRIC, 4, 24));
		register(new Skill("garu", "Garu", Element.WIND, 4, 24));
		register(new Skill("eiha", "Eiha", Element.CURSE, 4, 24));
		register(new Skill("maeiga", "Maeiga", Element.CURSE, 12, 48));
		register(new Skill("kouha", "Kouha", Element.BLESS, 4, 24));
		register(new Skill("psio", "Psio", Element.PSYCHIC, 6, 30));
		register(new Skill("freila", "Freila", Element.NUCLEAR, 6, 30));
		register(new Skill("dia", "Dia", Element.SUPPORT, 3, 20));
		register(new Skill("diarama", "Diarama", Element.SUPPORT, 6, 40));
		register(new Skill("salvation", "Salvation", Element.SUPPORT, 14, 75));
		register(new Skill("megido", "Megido", Element.ALMIGHTY, 15, 55));
	}

	private SkillRegistry() {
	}

	private static void register(Skill skill) {
		SKILLS.put(skill.id(), skill);
	}

	public static Optional<Skill> get(String id) {
		return Optional.ofNullable(SKILLS.get(id));
	}

	public static Collection<Skill> all() {
		return Collections.unmodifiableCollection(SKILLS.values());
	}

	public static SkillData toData(Skill skill, int cooldownTicks, boolean unlocked) {
		return new SkillData(
			skill.id(),
			skill.name(),
			skill.element(),
			skill.spCost(),
			Math.max(0, cooldownTicks),
			unlocked
		);
	}
}
