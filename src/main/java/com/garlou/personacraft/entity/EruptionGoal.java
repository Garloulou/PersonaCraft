package com.garlou.personacraft.entity;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.persona.Element;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Attaque à distance annoncée : un cercle se dessine sous le joueur, puis le sol éclate. Il suffit de bouger. */
class EruptionGoal extends Goal {
	private static final int WINDUP = 26;
	private final ShadowMob mob;
	private final double radius;
	private Vec3 mark;
	private int windup;
	private int nextUse;

	EruptionGoal(ShadowMob mob) {
		this.mob = mob;
		this.radius = mob.isBoss() ? 3 : 1.8;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || mob.tickCount < nextUse) {
			return false;
		}
		double distance = mob.distanceTo(target);
		return distance > 3.5 && distance < 14 && mob.hasLineOfSight(target);
	}

	@Override
	public boolean canContinueToUse() {
		return windup > 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		mark = mob.getTarget().position();
		windup = WINDUP;
		mob.getNavigation().stop();
		mob.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, mob.isBoss() ? 0.7f : 1.4f);
	}

	@Override
	public void stop() {
		windup = 0;
		nextUse = mob.tickCount + (mob.isBoss() ? 50 : 80) + mob.getRandom().nextInt(40);
	}

	@Override
	public void tick() {
		ServerLevel level = (ServerLevel) mob.level();
		Element element = mob.attackElement();
		ParticleOptions particle = CombatEngine.particle(element);
		mob.getLookControl().setLookAt(mark);
		windup--;
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8 + windup * 0.12;
			level.sendParticles(particle, mark.x + Math.cos(a) * radius, mark.y + 0.1, mark.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
		}
		if (windup == PersonaActor.CAST_LENGTH / 2) {
			mob.playCast();
		}
		if (windup > 0) {
			return;
		}
		level.sendParticles(particle, mark.x, mark.y + 0.6, mark.z, 50, radius * 0.4, 0.6, radius * 0.4, 0.06);
		level.playSound(null, mark.x, mark.y, mark.z, element == Element.ICE ? SoundEvents.GLASS_BREAK : SoundEvents.FIRECHARGE_USE,
			SoundSource.HOSTILE, 1, 0.8f);
		float damage = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.25f;
		for (Player player : level.getEntitiesOfClass(Player.class, new AABB(mark, mark).inflate(radius, 2, radius),
			p -> p.position().subtract(mark).horizontalDistance() <= radius)) {
			if (player.hurt(mob.damageSources().mobAttack(mob), damage * ShadowMob.resistance(player, element))) {
				if (element == Element.ICE) {
					player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), mob);
				} else {
					player.igniteForSeconds(2);
				}
			}
		}
	}
}
