package com.garlou.personacraft.combat;

import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PlayerPersonaState;
import com.garlou.personacraft.persona.Skill;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Lane B (PC2 - Core & Gameplay) combat engine for casting Persona skills.
 */
public final class CombatEngine {
	private static final double SKILL_RANGE = 12.0;
	private static final int DEFAULT_COOLDOWN_TICKS = 30;
	private static final int ONE_MORE_DURATION_TICKS = 80;

	private CombatEngine() {
	}

	public static boolean castSelectedSkill(ServerPlayer player) {
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		Skill skill = state.getSelectedSkill();
		if (skill == null) {
			player.sendSystemMessage(Component.literal("§c[PersonaCraft] Aucun skill disponible sur cette Persona."));
			return false;
		}

		int cooldown = state.getCooldown(skill.id());
		if (cooldown > 0) {
			player.sendSystemMessage(Component.literal(
				String.format("§e[PersonaCraft] %s en recharge (%ds).", skill.name(), Math.max(1, cooldown / 20))
			));
			return false;
		}

		if (!state.spendSp(skill.spCost())) {
			player.sendSystemMessage(Component.literal(
				String.format("§c[PersonaCraft] SP insuffisants (%d/%d requis).", state.getSp(), skill.spCost())
			));
			return false;
		}

		if (!state.isSummoned()) {
			state.setSummoned(true);
		}

		state.setCooldown(skill.id(), DEFAULT_COOLDOWN_TICKS);

		ServerLevel level = player.serverLevel();
		if (skill.element() == Element.SUPPORT) {
			float healAmount = Math.max(4.0f, skill.basePower() * 0.35f);
			player.heal(healAmount);
			state.heal(skill.basePower(), 0);
			level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.4, 0.4, 0.05);
			level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.2f);
			player.sendSystemMessage(Component.literal(
				String.format("§a[PersonaCraft] %s lance %s ! (+%.1f HP)", state.getActivePersona().name(), skill.name(), healAmount)
			));
			PersonaManager.syncToClient(player);
			return true;
		}

		LivingEntity target = findTargetInFront(player);
		if (target == null) {
			// Refund half SP if whiffed so testing/combat feels fair
			state.heal(0, skill.spCost() / 2);
			spawnElementParticles(level, skill.element(), player.getEyePosition().add(player.getLookAngle().scale(2.5)));
			level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.1f);
			player.sendSystemMessage(Component.literal(
				String.format("§7[PersonaCraft] %s lance %s dans le vide...", state.getActivePersona().name(), skill.name())
			));
			PersonaManager.syncToClient(player);
			return true;
		}

		boolean weaknessHit = isWeakness(target, skill.element());
		float baseDamage = skill.basePower() * 0.25f + state.getLevel() * 0.45f;
		float finalDamage = weaknessHit ? baseDamage * 1.5f : baseDamage;

		if (skill.element() == Element.PHYSICAL) {
			target.hurt(player.damageSources().playerAttack(player), finalDamage);
		} else {
			target.hurt(player.damageSources().magic(), finalDamage);
		}

		applyElementEffect(target, player, skill.element());
		spawnElementParticles(level, skill.element(), target.position().add(0, target.getBbHeight() * 0.6, 0));
		level.playSound(null, target.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, weaknessHit ? 1.45f : 1.0f);

		boolean killed = !target.isAlive();
		int xpGain = killed ? 75 : 25;
		int levelsGained = state.addXp(xpGain);

		if (weaknessHit || killed) {
			state.triggerOneMore(ONE_MORE_DURATION_TICKS);
		}

		StringBuilder msg = new StringBuilder();
		msg.append(String.format("§b[PersonaCraft] %s §f-> §e%s §f(%.1f dmg)", skill.name(), target.getName().getString(), finalDamage));
		if (weaknessHit) {
			msg.append(" §6[WEAK! 1 MORE!]");
		} else if (killed) {
			msg.append(" §6[1 MORE!]");
		}
		if (levelsGained > 0) {
			msg.append(String.format(" §d[LEVEL UP! Lv.%d]", state.getLevel()));
		}
		player.sendSystemMessage(Component.literal(msg.toString()));

		PersonaManager.syncToClient(player);
		return true;
	}

	private static LivingEntity findTargetInFront(ServerPlayer player) {
		Vec3 eyePos = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		AABB searchBox = player.getBoundingBox().expandTowards(look.scale(SKILL_RANGE)).inflate(2.0);
		List<LivingEntity> candidates = player.serverLevel().getEntitiesOfClass(
			LivingEntity.class,
			searchBox,
			entity -> entity != player && entity.isAlive() && player.hasLineOfSight(entity)
		);

		return candidates.stream()
			.filter(entity -> {
				Vec3 toEntity = entity.getEyePosition().subtract(eyePos).normalize();
				return toEntity.dot(look) >= 0.65;
			})
			.min(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)))
			.orElse(null);
	}

	private static boolean isWeakness(LivingEntity target, Element element) {
		if (target.getType().is(EntityTypeTags.UNDEAD)) {
			return element == Element.BLESS || element == Element.FIRE;
		}
		if (target.isSensitiveToWater()) {
			return element == Element.ICE;
		}
		return false;
	}

	private static void applyElementEffect(LivingEntity target, ServerPlayer caster, Element element) {
		switch (element) {
			case FIRE -> target.igniteForSeconds(3);
			case ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
			case ELECTRIC -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
			case WIND -> {
				Vec3 push = target.position().subtract(caster.position()).normalize().scale(0.8);
				target.push(push.x, 0.3, push.z);
			}
			default -> {
			}
		}
	}

	private static void spawnElementParticles(ServerLevel level, Element element, Vec3 pos) {
		ParticleOptions particle = switch (element) {
			case FIRE -> ParticleTypes.FLAME;
			case ICE -> ParticleTypes.SNOWFLAKE;
			case ELECTRIC -> ParticleTypes.ELECTRIC_SPARK;
			case WIND -> ParticleTypes.CLOUD;
			case CURSE -> ParticleTypes.WITCH;
			case BLESS -> ParticleTypes.END_ROD;
			case ALMIGHTY -> ParticleTypes.EXPLOSION;
			case SUPPORT -> ParticleTypes.HEART;
			default -> ParticleTypes.CRIT;
		};
		level.sendParticles(particle, pos.x, pos.y, pos.z, 14, 0.35, 0.35, 0.35, 0.08);
	}
}
