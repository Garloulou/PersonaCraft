package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.persona.Affinity;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.Personas;
import com.garlou.personacraft.persona.PlayerPersona;
import com.garlou.personacraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Une Ombre : la version sauvage d'un double. Une seule classe, paramétrée par l'id du type d'entité. */
public class ShadowMob extends Monster implements PersonaActor {
	private static final EntityDataAccessor<Boolean> STAGGERED = SynchedEntityData.defineId(ShadowMob.class, EntityDataSerializers.BOOLEAN);
	private static final float MASK_CHANCE = 0.2f;

	private int castTicks;

	public ShadowMob(EntityType<? extends ShadowMob> type, Level level) {
		super(type, level);
		xpReward = isBoss() ? 40 : 8;
	}

	public static AttributeSupplier.Builder attributes(double health, double damage, double speed) {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage)
			.add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 24);
	}

	/** Lu depuis le type et non stocké : registerGoals() s'exécute avant la fin du constructeur. */
	public Persona persona() {
		return Personas.get(EntityType.getKey(getType()).getPath());
	}

	public boolean floats() {
		return persona().id().equals("cinderbell");
	}

	public boolean isBoss() {
		return persona().id().equals("slagling");
	}

	/** Élément de l'attaque annoncée au sol. */
	Element attackElement() {
		return persona().id().equals("rimeling") ? Element.ICE : Element.FIRE;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new EruptionGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void tick() {
		super.tick();
		if (castTicks > 0) {
			castTicks--;
		}
		if (level() instanceof ServerLevel server) {
			entityData.set(STAGGERED, CombatEngine.isStaggered(this));
		} else if (random.nextInt(3) == 0) {
			level().addParticle(attackElement() == Element.ICE ? ParticleTypes.SNOWFLAKE : ParticleTypes.SMALL_FLAME,
				getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
		}
	}

	/** Le masque du joueur compte : porter un double faible à cet élément fait plus mal. */
	static float resistance(Player player, Element element) {
		if (player instanceof ServerPlayer server) {
			PlayerPersona state = PersonaService.state(server);
			if (state.awakened()) {
				Affinity affinity = state.persona().affinity(element);
				return affinity == Affinity.BLOCK ? 0.15f : affinity.multiplier;
			}
		}
		return 1;
	}

	@Override
	protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
		super.dropAllDeathLoot(level, source);
		if (getKillCredit() instanceof ServerPlayer player && PersonaService.state(player).awakened()) {
			if (getTags().contains(CombatEngine.FINALE_TAG) || random.nextFloat() < MASK_CHANCE) {
				spawnAtLocation(ModItems.mask(persona().id()));
			}
		}
	}

	void playCast() {
		level().broadcastEntityEvent(this, CAST_EVENT);
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == CAST_EVENT) {
			castTicks = CAST_LENGTH;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	public float castProgress(float partialTick) {
		if (castTicks > 0) {
			return Mth.clamp((CAST_LENGTH - castTicks + partialTick) / CAST_LENGTH, 0, 1);
		}
		return getAttackAnim(partialTick);
	}

	@Override
	public boolean isStaggeredPose() {
		return entityData.get(STAGGERED);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STAGGERED, false);
	}

	@Override
	public boolean canFreeze() {
		return attackElement() != Element.ICE && super.canFreeze();
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return !floats() && super.causeFallDamage(distance, multiplier, source);
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		if (!floats()) {
			playSound(SoundEvents.POWDER_SNOW_STEP, 0.3f, isBoss() ? 0.6f : 1.3f);
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return floats() ? SoundEvents.CHAIN_STEP : SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return floats() ? SoundEvents.ANVIL_HIT : SoundEvents.GLASS_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return floats() ? SoundEvents.CHAIN_BREAK : SoundEvents.GLASS_BREAK;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6f;
	}

	@Override
	public float getVoicePitch() {
		return isBoss() ? 0.5f : 0.8f + random.nextFloat() * 0.2f;
	}
}
