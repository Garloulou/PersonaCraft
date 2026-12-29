package com.garlou.personacraft.persona;

public record Skill(
	String id,
	String name,
	Element element,
	int spCost,
	int basePower
) {
}
