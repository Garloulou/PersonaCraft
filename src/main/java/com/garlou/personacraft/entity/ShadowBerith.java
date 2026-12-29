package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * Shadow: Berith — Fire-aligned. Drops Arsène mask.
 * <p>
 * Weak to ICE and BLESS. Resists FIRE. Nulls CURSE.
 */
public class ShadowBerith extends ShadowEntity {

	public static final Map<Element, Affinity> AFFINITIES = Map.of(
		Element.ICE,      Affinity.WEAK,
		Element.BLESS,    Affinity.WEAK,
		Element.FIRE,     Affinity.RESIST,
		Element.CURSE,    Affinity.NULL,
		Element.PHYSICAL, Affinity.NORMAL
	);

	public ShadowBerith(EntityType<? extends ShadowBerith> type, Level level) {
		super(type, level, AFFINITIES);
	}

	@Override
	public String getPersonaDropId() {
		return "arsene";
	}
}
