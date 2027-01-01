package com.garlou.personacraft.entity;

/** Ce que le modèle 3D a besoin de savoir pour animer un mob ou un double invoqué. */
public interface PersonaActor {
	int CAST_LENGTH = 16;
	/** Identifiant d'entity event qui déclenche le geste d'attaque côté client. */
	byte CAST_EVENT = 70;

	/** 0 au repos, puis 0 → 1 pendant le geste. */
	float castProgress(float partialTick);

	boolean isStaggeredPose();
}
