package com.garlou.personacraft.combat;

import com.garlou.personacraft.entity.ShadowMob;
import com.garlou.personacraft.persona.Affinity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Affinités de n'importe quelle cible. Ne lit que le type : même résultat sur le client (réticule) et le serveur. */
public final class Affinities {
	private Affinities() {
	}

	public static Affinity of(LivingEntity target, Element element) {
		if (element == Element.ALMIGHTY || element == Element.SUPPORT) {
			return Affinity.NORMAL;
		}
		if (target instanceof ShadowMob shadow) {
			return shadow.persona().affinity(element);
		}
		EntityType<?> type = target.getType();
		if (target.fireImmune()) {
			if (element == Element.FIRE) {
				return Affinity.BLOCK;
			}
			if (element == Element.ICE) {
				return Affinity.WEAK;
			}
		}
		if (type.is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES) && element == Element.ICE) {
			return Affinity.BLOCK;
		}
		if (type == EntityType.ENDERMAN || type == EntityType.PHANTOM) {
			return element == Element.LIGHT ? Affinity.WEAK : element == Element.SHADOW ? Affinity.RESIST : Affinity.NORMAL;
		}
		if (type.is(EntityTypeTags.UNDEAD)) {
			return switch (element) {
				case FIRE, LIGHT -> Affinity.WEAK;
				case SHADOW -> Affinity.RESIST;
				default -> Affinity.NORMAL;
			};
		}
		if (type.is(EntityTypeTags.ARTHROPOD) || type == EntityType.CREEPER) {
			return element == Element.ICE ? Affinity.WEAK : Affinity.NORMAL;
		}
		if (type.is(EntityTypeTags.ILLAGER) || type == EntityType.WITCH) {
			return element == Element.SHADOW ? Affinity.WEAK : Affinity.NORMAL;
		}
		return Affinity.NORMAL;
	}
}
