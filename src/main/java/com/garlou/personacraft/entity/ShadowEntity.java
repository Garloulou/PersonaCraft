package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.persona.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.Map;

/**
 * Base class for PersonaCraft Shadow mobs.
 * <p>
 * Subclasses define their elemental affinities, loot table and name.
 * Registered via {@link ShadowRegistry}.
 */
public abstract class ShadowEntity extends PathfinderMob {

	/** NBT tag that stores which Persona card this Shadow drops. */
	public static final String TAG_PERSONA_DROP = "PersonaDrop";

	private final Map<Element, Affinity> affinities;

	protected ShadowEntity(EntityType<? extends ShadowEntity> type, Level level,
							Map<Element, Affinity> affinities) {
		super(type, level);
		this.affinities = new EnumMap<>(affinities);
	}

	// ── Entity setup ──────────────────────────────────────────────────────────

	public static AttributeSupplier.Builder createBaseAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.ATTACK_DAMAGE, 3.0)
			.add(Attributes.MOVEMENT_SPEED, 0.26)
			.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	// ── Affinity ─────────────────────────────────────────────────────────────

	/**
	 * Returns this Shadow's affinity against the given element.
	 */
	public Affinity getAffinity(Element element) {
		return affinities.getOrDefault(element, Affinity.NORMAL);
	}

	// ── NBT ───────────────────────────────────────────────────────────────────

	/** ID of the Persona whose mask this Shadow can drop (may be null). */
	public abstract String getPersonaDropId();

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		String drop = getPersonaDropId();
		if (drop != null) {
			tag.putString(TAG_PERSONA_DROP, drop);
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
	}
}
