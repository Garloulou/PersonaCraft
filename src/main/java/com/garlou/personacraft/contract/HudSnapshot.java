package com.garlou.personacraft.contract;

/**
 * Shared HUD snapshot contract consumed by Lane A (PC1) and produced by Lane B (PC2).
 */
public record HudSnapshot(
	PersonaData activePersona,
	int hp,
	int maxHp,
	int sp,
	int maxSp,
	int selectedSkillIndex,
	boolean summoned,
	int oneMoreTicks
) {
	public static HudSnapshot empty() {
		return new HudSnapshot(null, 0, 0, 0, 0, 0, false, 0);
	}
}
