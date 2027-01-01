package com.garlou.personacraft.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Le double invoqué, visible par tous les joueurs. Purement visuel : sans collision, jamais sauvegardé.
 * Sa position est recalculée des deux côtés à partir du propriétaire, donc sans à-coups réseau.
 */
public class PersonaEntity extends Entity implements PersonaActor {
	private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PersonaEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<String> PERSONA = SynchedEntityData.defineId(PersonaEntity.class, EntityDataSerializers.STRING);
	private static final int LINGER_TICKS = 100;

	private int timeLeft = LINGER_TICKS;
	private int castTicks;
	/** 0 = derrière l'épaule, 1 = avancé pour attaquer (dans le champ de vision à la première personne). */
	private float forward;

	public PersonaEntity(EntityType<? extends PersonaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public void bind(ServerPlayer owner, String personaId) {
		entityData.set(OWNER, owner.getId());
		entityData.set(PERSONA, personaId);
		follow(owner);
		setOldPosAndRot();
	}

	public String personaId() {
		return entityData.get(PERSONA);
	}

	public void keepAlive() {
		timeLeft = LINGER_TICKS;
	}

	public void playCast() {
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
	public void tick() {
		super.tick();
		Entity owner = level().getEntity(entityData.get(OWNER));
		if (!level().isClientSide && (--timeLeft <= 0 || !(owner instanceof Player) || !owner.isAlive())) {
			discard();
			return;
		}
		if (castTicks > 0) {
			castTicks--;
		}
		forward = Mth.lerp(0.35f, forward, castTicks > 0 ? 1 : 0);
		if (owner != null) {
			follow(owner);
		}
	}

	private void follow(Entity owner) {
		Vec3 front = Vec3.directionFromRotation(0, owner.getYRot());
		Vec3 right = new Vec3(-front.z, 0, front.x);
		Vec3 pos = owner.position().add(right.scale(Mth.lerp(forward, 1.0, 2.3)))
			.add(front.scale(Mth.lerp(forward, -0.9, 3.4))).add(0, 0.35 + Math.sin(tickCount * 0.1) * 0.08, 0);
		setPos(pos);
		setRot(owner.getYRot(), 0);
	}

	@Override
	public float castProgress(float partialTick) {
		return castTicks <= 0 ? 0 : Mth.clamp((CAST_LENGTH - castTicks + partialTick) / CAST_LENGTH, 0, 1);
	}

	@Override
	public boolean isStaggeredPose() {
		return false;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		// Position calculée localement depuis le propriétaire.
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER, -1);
		builder.define(PERSONA, "vesper");
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
