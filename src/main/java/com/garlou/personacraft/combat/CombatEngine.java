package com.garlou.personacraft.combat;

import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.persona.Arcana;
import com.garlou.personacraft.persona.ArcanaPassives;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PlayerPersonaState;
import com.garlou.personacraft.persona.Skill;
import com.garlou.personacraft.persona.SkillRegistry;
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
	private static final double AOE_RADIUS = 4.5;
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

		boolean batonOneMore = state.getOneMoreTicks() > 0;
		int effectiveSpCost = batonOneMore ? Math.max(1, skill.spCost() / 2) : skill.spCost();
		if (!state.spendSp(effectiveSpCost)) {
			player.sendSystemMessage(Component.literal(
				String.format("§c[PersonaCraft] SP insuffisants (%d/%d requis).", state.getSp(), effectiveSpCost)
			));
			return false;
		}

		if (!state.isSummoned()) {
			state.setSummoned(true);
		}

		state.setCooldown(skill.id(), DEFAULT_COOLDOWN_TICKS);

		PersonaData personaData = state.toPersonaData();
		SkillData skillData = SkillRegistry.toData(skill, DEFAULT_COOLDOWN_TICKS, true);
		PersonaManager.sendCutIn(player, personaData, skillData);

		ServerLevel level = player.serverLevel();
		Arcana activeArcana = state.getActivePersona().arcana();
		if (skill.element() == Element.SUPPORT) {
			float healAmount = Math.max(4.0f, skill.basePower() * 0.35f) * ArcanaPassives.healMultiplier(activeArcana);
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

		LivingEntity primaryTarget = findTargetInFront(player);
		if (primaryTarget == null) {
			state.heal(0, effectiveSpCost / 2);
			spawnElementParticles(level, skill.element(), player.getEyePosition().add(player.getLookAngle().scale(2.5)));
			level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.1f);
			player.sendSystemMessage(Component.literal(
				String.format("§7[PersonaCraft] %s lance %s dans le vide...", state.getActivePersona().name(), skill.name())
			));
			PersonaManager.syncToClient(player);
			return true;
		}

		List<LivingEntity> targets = skill.element() == Element.ALMIGHTY
			? findAoeTargets(player, primaryTarget)
			: List.of(primaryTarget);

		boolean anyWeakness = false;
		boolean anyTechnical = false;
		boolean anyCritical = false;
		boolean anyNull = false;
		boolean anyResist = false;
		boolean anyRepel = false;
		boolean anyAbsorb = false;
		boolean anyKill = false;
		float totalDamage = 0f;
		int confidantRank = state.getConfidantRank(activeArcana);

		for (LivingEntity target : targets) {
			Affinity affinity = ElementalAffinity.evaluate(target, skill.element());

			if (affinity == Affinity.NULL) {
				anyNull = true;
				level.playSound(null, target.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 1.2f);
				spawnElementParticles(level, skill.element(), target.position().add(0, target.getBbHeight() * 0.6, 0));
				continue;
			}
			boolean technicalHit = ElementalAffinity.isTechnical(target, skill.element());
			boolean criticalHit = skill.element() == Element.PHYSICAL
				&& level.getRandom().nextFloat() < (0.20f + confidantRank * 0.02f);

			float baseDamage = (skill.basePower() * 0.25f + state.getLevel() * 0.45f) * ArcanaPassives.damageMultiplier(activeArcana);
			if (batonOneMore) {
				baseDamage *= 1.25f;
			}

			if (affinity == Affinity.REPEL) {
				anyRepel = true;
				// Reflect full damage back to the caster
				player.hurt(player.damageSources().magic(), baseDamage);
				level.playSound(null, target.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 0.7f);
				spawnElementParticles(level, skill.element(), target.position().add(0, target.getBbHeight() * 0.6, 0));
				// Reflected particles on the caster too
				spawnElementParticles(level, skill.element(), player.position().add(0, player.getBbHeight() * 0.6, 0));
				continue;
			}

			if (affinity == Affinity.ABSORB) {
				anyAbsorb = true;
				// Target heals for the base damage amount
				target.heal(baseDamage);
				level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.6f);
				level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
				continue;
			}

			float finalDamage = baseDamage * affinity.multiplier();
			if (technicalHit) {
				finalDamage *= 1.6f;
				anyTechnical = true;
			}
			if (criticalHit) {
				finalDamage *= 1.5f;
				anyCritical = true;
			}
			totalDamage += finalDamage;

			if (skill.element() == Element.PHYSICAL) {
				target.hurt(player.damageSources().playerAttack(player), finalDamage);
			} else {
				target.hurt(player.damageSources().magic(), finalDamage);
			}

			applyElementEffect(target, player, skill.element());
			spawnElementParticles(level, skill.element(), target.position().add(0, target.getBbHeight() * 0.6, 0));

			if (affinity == Affinity.WEAK) {
				anyWeakness = true;
			} else if (affinity == Affinity.RESIST) {
				anyResist = true;
			}
			if (!target.isAlive()) {
				anyKill = true;
			}
		}

		level.playSound(null, primaryTarget.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, (anyWeakness || anyTechnical || anyCritical) ? 1.45f : 1.0f);

		int rawXpGain = anyNull && totalDamage == 0f ? 0 : (anyKill ? 75 : 25) * targets.size();
		int xpGain = Math.round(rawXpGain * ArcanaPassives.xpMultiplier(activeArcana));
		int levelsGained = state.addXp(xpGain);

		if (anyWeakness || anyTechnical || anyCritical || anyKill) {
			state.triggerOneMore(ONE_MORE_DURATION_TICKS);
		}

		if (levelsGained > 0) {
			PersonaManager.sendToast(
				player,
				"LEVEL UP!",
				state.getActivePersona().name() + " Lv." + state.getLevel(),
				0xFFA855F7
			);
		} else if (anyTechnical) {
			PersonaManager.sendToast(
				player,
				"TECHNICAL! 1 MORE!",
				skill.name() + " -> " + primaryTarget.getName().getString(),
				0xFF38BDF8
			);
		} else if (anyCritical) {
			PersonaManager.sendToast(
				player,
				"CRITICAL! 1 MORE!",
				skill.name() + " -> " + primaryTarget.getName().getString(),
				0xFFFACC15
			);
		} else if (anyWeakness) {
			PersonaManager.sendToast(
				player,
				"WEAK! 1 MORE!",
				skill.name() + " -> " + primaryTarget.getName().getString(),
				0xFFFACC15
			);
		} else if (anyNull && totalDamage == 0f) {
			PersonaManager.sendToast(
				player,
				"NULL!",
				primaryTarget.getName().getString() + " bloque " + skill.element(),
				0xFF94A3B8
			);
		} else if (anyRepel) {
			PersonaManager.sendToast(
				player,
				"REPEL!",
				primaryTarget.getName().getString() + " renvoie " + skill.element(),
				0xFFEF4444
			);
		} else if (anyAbsorb) {
			PersonaManager.sendToast(
				player,
				"ABSORB!",
				primaryTarget.getName().getString() + " absorbe " + skill.element(),
				0xFF22C55E
			);
		}

		StringBuilder msg = new StringBuilder();
		msg.append(String.format("§b[PersonaCraft] %s §f-> §e%s §f(%.1f dmg)",
			skill.name(),
			targets.size() > 1 ? primaryTarget.getName().getString() + " (+" + (targets.size() - 1) + ")" : primaryTarget.getName().getString(),
			totalDamage));
		if (anyTechnical) {
			msg.append(" §b[TECHNICAL! 1 MORE!]");
		} else if (anyCritical) {
			msg.append(" §6[CRITICAL! 1 MORE!]");
		} else if (anyWeakness) {
			msg.append(" §6[WEAK! 1 MORE!]");
		} else if (anyNull && totalDamage == 0f) {
			msg.append(" §7[NULL!]");
		} else if (anyResist) {
			msg.append(" §7[RESIST]");
		} else if (anyRepel) {
			msg.append(" §c[REPEL!]");
		} else if (anyAbsorb) {
			msg.append(" §a[ABSORB!]");
		} else if (anyKill) {
			msg.append(" §6[1 MORE!]");
		}
		if (levelsGained > 0) {
			msg.append(String.format(" §d[LEVEL UP! Lv.%d]", state.getLevel()));
		}
		player.sendSystemMessage(Component.literal(msg.toString()));

		PersonaManager.markDirty(player);
		PersonaManager.syncToClient(player);
		return true;
	}

	public static boolean performAllOutAttack(ServerPlayer player) {
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		if (state.getOneMoreTicks() <= 0) {
			player.sendSystemMessage(Component.literal("§c[PersonaCraft] All-Out Attack disponible uniquement pendant un 1 MORE!"));
			return false;
		}
		state.consumeOneMore();

		ServerLevel level = player.serverLevel();
		AABB box = player.getBoundingBox().inflate(7.0);
		List<LivingEntity> targets = level.getEntitiesOfClass(
			LivingEntity.class,
			box,
			entity -> entity != player && entity.isAlive()
		);

		float damage = 26.0f + state.getLevel() * 1.2f;
		int kills = 0;
		for (LivingEntity target : targets) {
			target.hurt(player.damageSources().playerAttack(player), damage);
			target.push(0, 0.35, 0);
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 0.8, target.getZ(), 12, 0.4, 0.4, 0.4, 0.2);
			if (!target.isAlive()) {
				kills++;
			}
		}

		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 1.1f);

		int xpGain = targets.size() * 45 + kills * 75;
		int levelsGained = state.addXp(xpGain);

		PersonaManager.sendToast(
			player,
			"ALL-OUT ATTACK!",
			targets.size() + " cibles (" + kills + " KO)",
			0xFFE63946
		);
		if (levelsGained > 0) {
			PersonaManager.sendToast(
				player,
				"LEVEL UP!",
				state.getActivePersona().name() + " Lv." + state.getLevel(),
				0xFFA855F7
			);
		}

		player.sendSystemMessage(Component.literal(
			String.format("§4[PersonaCraft] ALL-OUT ATTACK ! §f%d cibles touchées (%.1f dmg, +%d XP)", targets.size(), damage, xpGain)
		));
		PersonaManager.markDirty(player);
		PersonaManager.syncToClient(player);
		return true;
	}

	public static boolean batonPass(ServerPlayer passer, ServerPlayer receiver) {
		if (passer.getUUID().equals(receiver.getUUID())) {
			passer.sendSystemMessage(Component.literal("§c[PersonaCraft] Impossible de passer le Baton à soi-même."));
			return false;
		}
		if (passer.distanceToSqr(receiver) > 256.0) {
			passer.sendSystemMessage(Component.literal("§c[PersonaCraft] Coéquipier trop loin (> 16 blocs)."));
			return false;
		}
		PlayerPersonaState passerState = PersonaManager.getOrCreate(passer);
		if (passerState.getOneMoreTicks() <= 0) {
			passer.sendSystemMessage(Component.literal("§c[PersonaCraft] Baton Pass disponible uniquement pendant un 1 MORE!"));
			return false;
		}
		passerState.consumeOneMore();
		PersonaManager.markDirty(passer);
		PersonaManager.syncToClient(passer);

		PlayerPersonaState receiverState = PersonaManager.getOrCreate(receiver);
		receiverState.triggerOneMore(100);
		receiverState.heal(0, 15);
		receiver.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, true, false));
		PersonaManager.markDirty(receiver);
		PersonaManager.syncToClient(receiver);

		passer.serverLevel().playSound(null, receiver.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.4f);
		PersonaManager.sendToast(passer, "BATON PASS!", "Passé à " + receiver.getName().getString(), 0xFF38BDF8);
		PersonaManager.sendToast(receiver, "BATON PASS!", "De " + passer.getName().getString() + " (+15 SP, +25% DMG)", 0xFF38BDF8);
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

	private static List<LivingEntity> findAoeTargets(ServerPlayer player, LivingEntity center) {
		AABB box = center.getBoundingBox().inflate(AOE_RADIUS);
		List<LivingEntity> list = player.serverLevel().getEntitiesOfClass(
			LivingEntity.class,
			box,
			entity -> entity != player && entity.isAlive()
		);
		return list.isEmpty() ? List.of(center) : list;
	}

	private static void applyElementEffect(LivingEntity target, ServerPlayer caster, Element element) {
		switch (element) {
			case FIRE -> target.igniteForSeconds(3);
			case ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
			case ELECTRIC -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
			case PSYCHIC -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 0));
			case NUCLEAR -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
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
			case PSYCHIC -> ParticleTypes.PORTAL;
			case NUCLEAR -> ParticleTypes.LAVA;
			case CURSE -> ParticleTypes.WITCH;
			case BLESS -> ParticleTypes.END_ROD;
			case ALMIGHTY -> ParticleTypes.EXPLOSION;
			case SUPPORT -> ParticleTypes.HEART;
			default -> ParticleTypes.CRIT;
		};
		level.sendParticles(particle, pos.x, pos.y, pos.z, 14, 0.35, 0.35, 0.35, 0.08);
	}
}
