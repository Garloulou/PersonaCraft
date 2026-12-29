package com.garlou.personacraft.combat;

import com.garlou.personacraft.entity.ShadowEntity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Evaluates Persona elemental affinities (WEAK, NORMAL, RESIST, NULL, REPEL, ABSORB)
 * for Minecraft entities.
 * <p>
 * Priority order:
 * <ol>
 *   <li>Exact EntityType override table</li>
 *   <li>Reaper / Shadow tags</li>
 *   <li>Custom {@link ShadowEntity} affinity tables</li>
 *   <li>Fire immunity flag</li>
 *   <li>EntityType tag (UNDEAD, AQUATIC, ARTHROPOD, ILLAGER)</li>
 *   <li>Default: NORMAL</li>
 * </ol>
 */
public final class ElementalAffinity {

	public enum Affinity {
		WEAK   (1.5f),
		NORMAL (1.0f),
		RESIST (0.5f),
		NULL   (0.0f),
		/** Sends the attack back to the caster at full power. Damage to target = 0. */
		REPEL  (0.0f),
		/** Target heals for the damage amount. Net target damage = 0. */
		ABSORB (0.0f);

		private final float multiplier;

		Affinity(float multiplier) {
			this.multiplier = multiplier;
		}

		public float multiplier() {
			return multiplier;
		}

		public boolean triggersOneMore() {
			return this == WEAK;
		}

		/** True when the attack deals 0 damage to the target regardless of reason. */
		public boolean noDamage() {
			return this == NULL || this == REPEL || this == ABSORB;
		}
	}

	// ── Per-EntityType override table ─────────────────────────────────────────

	private static final Map<EntityType<?>, Map<Element, Affinity>> TYPE_TABLE = new HashMap<>();

	static {
		// Undead-specific overrides (beyond the tag default)
		set(EntityType.DROWNED,
			e(Element.ELECTRIC, Affinity.NULL),
			e(Element.ICE,      Affinity.RESIST));
		set(EntityType.HUSK,
			e(Element.ICE,  Affinity.WEAK),
			e(Element.FIRE, Affinity.RESIST));
		set(EntityType.STRAY,
			e(Element.ICE, Affinity.ABSORB));
		set(EntityType.WITHER_SKELETON,
			e(Element.FIRE, Affinity.NULL),
			e(Element.CURSE, Affinity.ABSORB));
		set(EntityType.WITHER,
			e(Element.FIRE,    Affinity.NULL),
			e(Element.CURSE,   Affinity.ABSORB),
			e(Element.BLESS,   Affinity.WEAK),
			e(Element.PHYSICAL, Affinity.RESIST));

		// Fire / Nether
		set(EntityType.BLAZE,
			e(Element.ICE,  Affinity.WEAK),
			e(Element.FIRE, Affinity.ABSORB),
			e(Element.WIND, Affinity.RESIST));
		set(EntityType.MAGMA_CUBE,
			e(Element.ICE,      Affinity.WEAK),
			e(Element.FIRE,     Affinity.ABSORB),
			e(Element.ELECTRIC, Affinity.NULL));
		set(EntityType.GHAST,
			e(Element.ICE,  Affinity.WEAK),
			e(Element.FIRE, Affinity.NULL),
			e(Element.WIND, Affinity.RESIST));

		// Water / Aquatic
		set(EntityType.GUARDIAN,
			e(Element.ELECTRIC, Affinity.WEAK),
			e(Element.ICE,      Affinity.WEAK),
			e(Element.FIRE,     Affinity.RESIST));
		set(EntityType.ELDER_GUARDIAN,
			e(Element.ELECTRIC, Affinity.WEAK),
			e(Element.ICE,      Affinity.RESIST),
			e(Element.FIRE,     Affinity.RESIST),
			e(Element.BLESS,    Affinity.NULL));
		set(EntityType.DROWNED,  // also aquatic
			e(Element.ELECTRIC, Affinity.NULL));

		// Arthropod / Poison
		set(EntityType.CAVE_SPIDER,
			e(Element.FIRE, Affinity.WEAK),
			e(Element.ICE,  Affinity.RESIST));
		set(EntityType.SILVERFISH,
			e(Element.FIRE,  Affinity.WEAK),
			e(Element.BLESS, Affinity.WEAK));

		// End / Psychic
		set(EntityType.ENDERMAN,
			e(Element.BLESS,   Affinity.WEAK),
			e(Element.PSYCHIC, Affinity.RESIST),
			e(Element.CURSE,   Affinity.RESIST));
		set(EntityType.ENDER_DRAGON,
			e(Element.BLESS,    Affinity.WEAK),
			e(Element.ICE,      Affinity.WEAK),
			e(Element.FIRE,     Affinity.RESIST),
			e(Element.CURSE,    Affinity.NULL),
			e(Element.ALMIGHTY, Affinity.RESIST));

		// Creeper / Nuclear
		set(EntityType.CREEPER,
			e(Element.FIRE,    Affinity.WEAK),
			e(Element.ELECTRIC, Affinity.RESIST),
			e(Element.NUCLEAR,  Affinity.ABSORB));

		// Slimes
		set(EntityType.SLIME,
			e(Element.FIRE,     Affinity.WEAK),
			e(Element.ICE,      Affinity.WEAK),
			e(Element.ELECTRIC, Affinity.NULL));

		// Witch
		set(EntityType.WITCH,
			e(Element.FIRE,    Affinity.WEAK),
			e(Element.PSYCHIC, Affinity.RESIST));
	}

	private ElementalAffinity() {}

	// ── Public API ────────────────────────────────────────────────────────────

	public static Affinity evaluate(LivingEntity target, Element element) {
		if (element == Element.ALMIGHTY || element == Element.SUPPORT) {
			return Affinity.NORMAL;
		}

		// 1. Reaper special case
		if (target.getTags().contains(ShadowEncounterManager.REAPER_TAG)) {
			return switch (element) {
				case BLESS    -> Affinity.WEAK;
				case PHYSICAL, CURSE -> Affinity.RESIST;
				default       -> Affinity.NORMAL;
			};
		}

		// 1b. Custom Shadow entities carry their own affinity table
		if (target instanceof ShadowEntity shadow) {
			return shadow.getAffinity(element);
		}

		// 2. Per-EntityType override
		Map<Element, Affinity> row = TYPE_TABLE.get(target.getType());
		if (row != null) {
			Affinity override = row.get(element);
			if (override != null) {
				return override;
			}
		}

		// 3. Fire immunity flag
		if (target.fireImmune()) {
			if (element == Element.FIRE)  return Affinity.NULL;
			if (element == Element.ICE)   return Affinity.WEAK;
		}

		// 4. EntityType tags
		if (target.getType().is(EntityTypeTags.UNDEAD)) {
			return switch (element) {
				case BLESS, FIRE -> Affinity.WEAK;
				case CURSE       -> Affinity.RESIST;
				default          -> Affinity.NORMAL;
			};
		}
		if (target.isSensitiveToWater() && element == Element.ICE) {
			return Affinity.WEAK;
		}
		if (target.getType().is(EntityTypeTags.AQUATIC)) {
			if (element == Element.ELECTRIC) return Affinity.WEAK;
			if (element == Element.ICE)      return Affinity.RESIST;
		}
		if (target.getType().is(EntityTypeTags.ARTHROPOD)) {
			if (element == Element.FIRE || element == Element.WIND) return Affinity.WEAK;
		}
		if (target.getType().is(EntityTypeTags.ILLAGER)) {
			if (element == Element.PSYCHIC || element == Element.CURSE) return Affinity.WEAK;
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

	// Helpers

	@SafeVarargs
	private static void set(EntityType<?> type, Map.Entry<Element, Affinity>... pairs) {
		Map<Element, Affinity> row = TYPE_TABLE.computeIfAbsent(type, k -> new EnumMap<>(Element.class));
		for (var p : pairs) {
			row.put(p.getKey(), p.getValue());
		}
	}

	private static Map.Entry<Element, Affinity> e(Element el, Affinity af) {
		return Map.entry(el, af);
	}
}