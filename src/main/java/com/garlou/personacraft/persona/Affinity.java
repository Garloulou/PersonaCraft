package com.garlou.personacraft.persona;

public enum Affinity {
	WEAK(1.5f), NORMAL(1f), RESIST(0.5f), BLOCK(0f);

	public final float multiplier;

	Affinity(float multiplier) {
		this.multiplier = multiplier;
	}
}
