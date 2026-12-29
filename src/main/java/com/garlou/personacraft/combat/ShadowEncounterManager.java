package com.garlou.personacraft.combat;

import com.garlou.personacraft.persona.PersonaItems;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PlayerPersonaState;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Manages Shadow encounters, Shadow mob spawning, and Velvet loot drops on entity death.
 */
public final class ShadowEncounterManager {
	public static final String SHADOW_TAG = "personacraft:shadow";
	public static final String REAPER_TAG = "personacraft:reaper";

	private ShadowEncounterManager() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(ShadowEncounterManager::onEntityDeath);
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof Monster monster
				&& world.isNight()
				&& !monster.getTags().contains(SHADOW_TAG)
				&& !monster.getTags().contains("personacraft:checked")
			) {
				monster.addTag("personacraft:checked");
				if (world.getRandom().nextFloat() < 0.08f) {
					int tier = world.getRandom().nextFloat() < 0.25f ? 2 : 1;
					promoteToShadow(monster, tier);
				}
			}
		});
	}

	private static void promoteToShadow(Mob shadow, int tier) {
		shadow.addTag(SHADOW_TAG);
		shadow.addTag(SHADOW_TAG + "_tier_" + tier);
		shadow.setCustomName(Component.literal(tier == 2 ? "§5Wild Shadow [Arcana Death]" : "§5Wild Shadow [Arcana Fool]"));
		shadow.setCustomNameVisible(true);
		shadow.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 180, 0));
	}

	public static void spawnShadow(ServerPlayer player, int tier) {
		int clampedTier = Math.max(1, Math.min(3, tier));
		ServerLevel level = player.serverLevel();
		Vec3 forward = player.getLookAngle().normalize().scale(5.0);
		Vec3 spawnPos = player.position().add(forward.x, 0.2, forward.z);

		Mob shadow = switch (clampedTier) {
			case 1 -> EntityType.SKELETON.create(level);
			case 2 -> EntityType.WITHER_SKELETON.create(level);
			default -> EntityType.BLAZE.create(level);
		};
		if (shadow == null) {
			return;
		}

		shadow.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot() + 180f, 0f);
		shadow.addTag(SHADOW_TAG);
		shadow.addTag(SHADOW_TAG + "_tier_" + clampedTier);
		String title = switch (clampedTier) {
			case 1 -> "§5Shadow [Arcana Fool]";
			case 2 -> "§5Shadow [Arcana Death]";
			default -> "§4Disaster Shadow [Arcana Tower]";
		};
		shadow.setCustomName(Component.literal(title));
		shadow.setCustomNameVisible(true);

		var maxHpAttr = shadow.getAttribute(Attributes.MAX_HEALTH);
		if (maxHpAttr != null) {
			double hp = 30.0 + clampedTier * 20.0;
			maxHpAttr.setBaseValue(hp);
			shadow.setHealth((float) hp);
		}
		shadow.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 120, 0));
		if (clampedTier >= 2) {
			shadow.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
		}

		level.addFreshEntity(shadow);
		level.sendParticles(ParticleTypes.WITCH, spawnPos.x, spawnPos.y + 1.0, spawnPos.z, 25, 0.6, 0.8, 0.6, 0.1);
		level.playSound(null, shadow.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6f, 1.4f);

		PersonaManager.sendToast(
			player,
			"SHADOW ENCOUNTER!",
			"Tier " + clampedTier + " Shadow apparue !",
			0xFFA855F7
		);
	}

	public static void spawnReaper(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		Vec3 forward = player.getLookAngle().normalize().scale(6.0);
		Vec3 spawnPos = player.position().add(forward.x, 0.2, forward.z);

		Mob reaper = EntityType.WITHER_SKELETON.create(level);
		if (reaper == null) {
			return;
		}
		reaper.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot() + 180f, 0f);
		reaper.addTag(SHADOW_TAG);
		reaper.addTag(REAPER_TAG);
		reaper.setCustomName(Component.literal("§4The Reaper [Arcana Death]"));
		reaper.setCustomNameVisible(true);

		var maxHpAttr = reaper.getAttribute(Attributes.MAX_HEALTH);
		if (maxHpAttr != null) {
			maxHpAttr.setBaseValue(250.0);
			reaper.setHealth(250.0f);
		}
		reaper.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
		reaper.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
		reaper.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 300, 1));
		reaper.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 300, 0));
		reaper.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 300, 0));

		level.addFreshEntity(reaper);
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spawnPos.x, spawnPos.y + 1.0, spawnPos.z, 40, 0.8, 1.0, 0.8, 0.1);
		level.playSound(null, reaper.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.8f, 0.9f);

		PersonaManager.sendToast(
			player,
			"THE REAPER APPEARS!",
			"Boss Arcana Death — Faiblesse: BLESS",
			0xFFDC2626
		);
	}

	private static void onEntityDeath(LivingEntity entity, DamageSource source) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			return;
		}

		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		RandomSource random = level.getRandom();
		boolean isShadow = entity.getTags().contains(SHADOW_TAG);
		boolean isReaper = entity.getTags().contains(REAPER_TAG);

		if (isReaper) {
			entity.spawnAtLocation(new ItemStack(PersonaItems.VELVET_SP_DROP, 3));
			entity.spawnAtLocation(new ItemStack(PersonaItems.VELVET_SKILL_CARD, 2));
			entity.spawnAtLocation(new ItemStack(PersonaItems.PHANTOM_MASK, 1));
			entity.spawnAtLocation(new ItemStack(Items.DIAMOND, 2));

			int levelsGained = state.addXp(500);
			PersonaManager.markDirty(player);
			PersonaManager.syncToClient(player);
			PersonaManager.sendToast(player, "REAPER VANQUISHED!", "+500 XP & Trésor Velvet", 0xFFFACC15);
			if (levelsGained > 0) {
				PersonaManager.sendToast(
					player,
					"LEVEL UP!",
					state.getActivePersona().name() + " Lv." + state.getLevel(),
					0xFFA855F7
				);
			}
		} else if (isShadow) {
			VelvetChallengeManager.onMobKilled(player, entity.getUUID());
			int tier = 1;
			if (entity.getTags().contains(SHADOW_TAG + "_tier_3")) {
				tier = 3;
			} else if (entity.getTags().contains(SHADOW_TAG + "_tier_2")) {
				tier = 2;
			}

			entity.spawnAtLocation(new ItemStack(PersonaItems.VELVET_SP_DROP, tier));
			if (tier >= 2 || random.nextFloat() < 0.35f) {
				entity.spawnAtLocation(new ItemStack(PersonaItems.VELVET_SKILL_CARD, 1));
			}
			if (tier == 3 && random.nextFloat() < 0.5f) {
				entity.spawnAtLocation(new ItemStack(PersonaItems.PHANTOM_MASK, 1));
			}

			int bonusXp = 60 * tier;
			int levelsGained = state.addXp(bonusXp);
			int oldRank = state.getConfidantRank(state.getActivePersona().arcana());
			int newRank = state.rankUpConfidant(state.getActivePersona().arcana());
			PersonaManager.markDirty(player);
			PersonaManager.syncToClient(player);
			PersonaManager.sendToast(
				player,
				"SHADOW DEFEATED!",
				"+" + bonusXp + " XP & Velvet Loot",
				0xFFFACC15
			);
			if (newRank > oldRank) {
				PersonaManager.sendToast(
					player,
					"CONFIDANT RANK UP!",
					state.getActivePersona().arcana() + " Rank " + newRank,
					0xFF38BDF8
				);
			}
			if (levelsGained > 0) {
				PersonaManager.sendToast(
					player,
					"LEVEL UP!",
					state.getActivePersona().name() + " Lv." + state.getLevel(),
					0xFFA855F7
				);
			}
		} else if (entity instanceof Monster && state.isSummoned()) {
			if (random.nextFloat() < 0.15f) {
				entity.spawnAtLocation(new ItemStack(PersonaItems.VELVET_SP_DROP, 1));
			}
			int levelsGained = state.addXp(15);
			PersonaManager.markDirty(player);
			PersonaManager.syncToClient(player);
			if (levelsGained > 0) {
				PersonaManager.sendToast(
					player,
					"LEVEL UP!",
					state.getActivePersona().name() + " Lv." + state.getLevel(),
					0xFFA855F7
				);
			}
		}
	}
}
