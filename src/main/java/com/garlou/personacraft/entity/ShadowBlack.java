package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * Shadow: Black Ooze — Curse-aligned, tank. Drops Orpheus mask.
 * <p>
 * Weak to BLESS and PSYCHIC. Absorbs CURSE. Resists PHYSICAL.
 * Nulls ELECTRIC.
 */
public class ShadowBlack extends ShadowEntity {

	public static final Map<Element, Affinity> AFFINITIES = Map.of(
		Element.BLESS,    Affinity.WEAK,
		Element.PSYCHIC,  Affinity.WEAK,
		Element.CURSE,    Affinity.ABSORB,
		Element.PHYSICAL, Affinity.RESIST,
		Element.ELECTRIC, Affinity.NULL
	);

	public ShadowBlack(EntityType<? extends ShadowBlack> type, Level level) {
		super(type, level, AFFINITIES);
	}

	@Override
	public String getPersonaDropId() {
		return "orpheus";
	}
}
