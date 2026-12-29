package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * Shadow: Aigle — Wind-aligned. Drops Pixie mask.
 * <p>
 * Weak to ELECTRIC. Resists WIND. Nulls PHYSICAL.
 */
public class ShadowAigle extends ShadowEntity {

	public static final Map<Element, Affinity> AFFINITIES = Map.of(
		Element.ELECTRIC, Affinity.WEAK,
		Element.WIND,     Affinity.RESIST,
		Element.PHYSICAL, Affinity.NULL,
		Element.FIRE,     Affinity.NORMAL,
		Element.ICE,      Affinity.NORMAL
	);

	public ShadowAigle(EntityType<? extends ShadowAigle> type, Level level) {
		super(type, level, AFFINITIES);
	}

	@Override
	public String getPersonaDropId() {
		return "pixie";
	}
}
