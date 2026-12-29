package com.garlou.personacraft.combat;

import com.garlou.personacraft.persona.Element;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Evaluates Persona elemental affinities (WEAK, NORMAL, RESIST, NULL) for Minecraft entities.
 */
public final class ElementalAffinity {
	public enum Affinity {
		WEAK(1.5f),
		NORMAL(1.0f),
		RESIST(0.5f),
		NULL(0.0f);

		private final float multiplier;

		Affinity(float multiplier) {
			this.multiplier = multiplier;
		}

		public float multiplier() {
			return multiplier;
		}
	}

	private ElementalAffinity() {
	}

	public static Affinity evaluate(LivingEntity target, Element element) {
		if (element == Element.ALMIGHTY || element == Element.SUPPORT) {
			return Affinity.NORMAL;
		}
		if (target.getTags().contains(ShadowEncounterManager.REAPER_TAG)) {
			if (element == Element.BLESS) {
				return Affinity.WEAK;
			}
			if (element == Element.PHYSICAL || element == Element.CURSE) {
				return Affinity.RESIST;
			}
			return Affinity.NORMAL;
		}
		if (target.fireImmune()) {
			if (element == Element.FIRE) {
				return Affinity.NULL;
			}
			if (element == Element.ICE) {
				return Affinity.WEAK;
			}
		}
		if (target.getType().is(EntityTypeTags.UNDEAD)) {
			if (element == Element.BLESS || element == Element.FIRE) {
				return Affinity.WEAK;
			}
			if (element == Element.CURSE) {
				return Affinity.RESIST;
			}
		}
		if (target.isSensitiveToWater() && element == Element.ICE) {
			return Affinity.WEAK;
		}
		if (target.getType().is(EntityTypeTags.AQUATIC)) {
			if (element == Element.ELECTRIC) {
				return Affinity.WEAK;
			}
			if (element == Element.ICE) {
				return Affinity.RESIST;
			}
		}
		if (target.getType().is(EntityTypeTags.ARTHROPOD)) {
			if (element == Element.FIRE || element == Element.WIND) {
				return Affinity.WEAK;
			}
		}
		if (target.getType().is(EntityTypeTags.ILLAGER)) {
			if (element == Element.PSYCHIC || element == Element.CURSE) {
				return Affinity.WEAK;
			}
		}
		return Affinity.NORMAL;
	}

	public static boolean isTechnical(LivingEntity target, Element element) {
		return switch (element) {
			case PSYCHIC -> target.hasEffect(MobEffects.GLOWING)
				|| target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
				|| target.hasEffect(MobEffects.LEVITATION);
			case NUCLEAR -> target.isOnFire() || target.hasEffect(MobEffects.WEAKNESS);
			case WIND -> target.isOnFire();
			case ICE -> target.isInWaterOrRain();
			default -> false;
		};
	}
}
