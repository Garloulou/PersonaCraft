package com.garlou.personacraft.combat;

import com.garlou.personacraft.persona.PersonaItems;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PlayerPersonaState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages 3-wave Velvet Room Challenge trials for players.
 */
public final class VelvetChallengeManager {
	private static final int TOTAL_WAVES = 3;

	private static final class TrialState {
		int wave;
		final Set<UUID> remainingMobs = new HashSet<>();

		TrialState(int wave) {
			this.wave = wave;
		}
	}

	private static final Map<UUID, TrialState> ACTIVE_TRIALS = new ConcurrentHashMap<>();

	private VelvetChallengeManager() {
	}

	public static boolean startTrial(ServerPlayer player) {
		if (ACTIVE_TRIALS.containsKey(player.getUUID())) {
			player.sendSystemMessage(Component.literal("§e[Velvet Trial] Une épreuve est déjà en cours !"));
			return false;
		}
		TrialState trial = new TrialState(1);
		ACTIVE_TRIALS.put(player.getUUID(), trial);
		spawnWave(player, trial);
		return true;
	}

	public static boolean stopTrial(ServerPlayer player) {
		TrialState removed = ACTIVE_TRIALS.remove(player.getUUID());
		if (removed == null) {
			player.sendSystemMessage(Component.literal("§7[Velvet Trial] Aucune épreuve en cours."));
			return false;
		}
		player.sendSystemMessage(Component.literal("§c[Velvet Trial] Épreuve annulée."));
		return true;
	}

	public static void showStatus(ServerPlayer player) {
		TrialState trial = ACTIVE_TRIALS.get(player.getUUID());
		if (trial == null) {
			player.sendSystemMessage(Component.literal("§7[Velvet Trial] Inactive. Utilise /persona challenge start."));
		} else {
			player.sendSystemMessage(Component.literal(
				String.format("§9[Velvet Trial] Vague %d/%d — %d Shadow(s) restante(s).",
					trial.wave, TOTAL_WAVES, trial.remainingMobs.size())
			));
		}
	}

	public static void onMobKilled(ServerPlayer player, UUID mobUuid) {
		TrialState trial = ACTIVE_TRIALS.get(player.getUUID());
		if (trial == null || !trial.remainingMobs.remove(mobUuid)) {
			return;
		}
		if (!trial.remainingMobs.isEmpty()) {
			return;
		}
		if (trial.wave < TOTAL_WAVES) {
			trial.wave++;
			spawnWave(player, trial);
			return;
		}

		ACTIVE_TRIALS.remove(player.getUUID());
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.restoreAll();
		int levelsGained = state.addXp(300);
		PersonaManager.markDirty(player);
		PersonaManager.syncToClient(player);

		player.getInventory().add(new ItemStack(PersonaItems.VELVET_SKILL_CARD, 2));
		player.getInventory().add(new ItemStack(PersonaItems.PHANTOM_MASK, 1));
		player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.1f);
		PersonaManager.sendToast(player, "VELVET TRIAL CLEARED!", "+300 XP & 2x Skill Card", 0xFFFACC15);
		if (levelsGained > 0) {
			PersonaManager.sendToast(
				player,
				"LEVEL UP!",
				state.getActivePersona().name() + " Lv." + state.getLevel(),
				0xFFA855F7
			);
		}
		player.sendSystemMessage(Component.literal("§6[Velvet Trial] Épreuve terminée ! +300 XP, HP/SP restaurés, 2x Skill Card + Phantom Mask !"));
	}

	private static void spawnWave(ServerPlayer player, TrialState trial) {
		ServerLevel level = player.serverLevel();
		int[] tiers = switch (trial.wave) {
			case 1 -> new int[]{1, 1};
			case 2 -> new int[]{2, 2, 1};
			default -> new int[]{3, 2};
		};

		for (int i = 0; i < tiers.length; i++) {
			double angle = (Math.PI * 2.0 * i) / tiers.length;
			Vec3 pos = player.position().add(Math.cos(angle) * 5.0, 0.2, Math.sin(angle) * 5.0);
			Mob shadow = spawnTrialShadow(level, pos, tiers[i]);
			if (shadow != null) {
				trial.remainingMobs.add(shadow.getUUID());
			}
		}

		PersonaManager.sendToast(
			player,
			"VELVET TRIAL: WAVE " + trial.wave + "/" + TOTAL_WAVES,
			tiers.length + " Shadows invoquées !",
			0xFF60A5FA
		);
		player.sendSystemMessage(Component.literal(
			String.format("§9[Velvet Trial] Vague %d/%d (%d Shadows) !", trial.wave, TOTAL_WAVES, tiers.length)
		));
	}

	private static Mob spawnTrialShadow(ServerLevel level, Vec3 pos, int tier) {
		Mob shadow = switch (tier) {
			case 1 -> EntityType.SKELETON.create(level);
			case 2 -> EntityType.WITHER_SKELETON.create(level);
			default -> EntityType.BLAZE.create(level);
		};
		if (shadow == null) {
			return null;
		}
		shadow.moveTo(pos.x, pos.y, pos.z, 0f, 0f);
		shadow.addTag(ShadowEncounterManager.SHADOW_TAG);
		shadow.addTag(ShadowEncounterManager.SHADOW_TAG + "_tier_" + tier);
		shadow.setCustomName(Component.literal("§5Trial Shadow [Tier " + tier + "]"));
		shadow.setCustomNameVisible(true);
		var maxHpAttr = shadow.getAttribute(Attributes.MAX_HEALTH);
		if (maxHpAttr != null) {
			double hp = 28.0 + tier * 18.0;
			maxHpAttr.setBaseValue(hp);
			shadow.setHealth((float) hp);
		}
		shadow.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 180, 0));
		if (tier >= 2) {
			shadow.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		}
		level.addFreshEntity(shadow);
		level.sendParticles(ParticleTypes.WITCH, pos.x, pos.y + 1.0, pos.z, 18, 0.5, 0.7, 0.5, 0.08);
		return shadow;
	}
}
