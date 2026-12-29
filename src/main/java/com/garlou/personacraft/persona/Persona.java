package com.garlou.personacraft.persona;

import java.util.List;

public record Persona(
	String id,
	String name,
	Arcana arcana,
	int level,
	int maxHp,
	int maxSp,
	List<Skill> skills
) {
}
