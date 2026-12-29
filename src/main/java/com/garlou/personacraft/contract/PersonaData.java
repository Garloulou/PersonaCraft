package com.garlou.personacraft.contract;

import com.garlou.personacraft.persona.Arcana;
import java.util.List;

/**
 * Shared contract between Lane A (PC1 - UI) and Lane B (PC2 - Core).
 */
public record PersonaData(
	String id,
	String displayName,
	Arcana arcana,
	int level,
	int currentXp,
	int nextLevelXp,
	List<SkillData> skills
) {
}
