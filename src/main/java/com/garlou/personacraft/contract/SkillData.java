package com.garlou.personacraft.contract;

import com.garlou.personacraft.persona.Element;

/**
 * Shared contract between Lane A (PC1 - UI) and Lane B (PC2 - Core).
 */
public record SkillData(
	String id,
	String displayName,
	Element element,
	int spCost,
	int cooldownTicks,
	boolean unlocked
) {
}
