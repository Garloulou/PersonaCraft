package com.garlou.personacraft.persona;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Passive gameplay bonuses granted by each Persona's Arcana while summoned.
 */
public final class ArcanaPassives {
	private ArcanaPassives() {
	}

	public static void applyTick(ServerPlayer player, PlayerPersonaState state, long gameTime) {
		if (!state.isSummoned() || gameTime % 20L != 0L) {
			return;
		}
		Arcana arcana = state.getActivePersona().arcana();
		switch (arcana) {
			case FOOL -> {
				if (state.getOneMoreTicks() > 0) {
					player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false));
				}
			}
			case MAGICIAN -> {
				if (state.getSp() < state.getMaxSp()) {
					state.heal(0, 1);
				}
			}
			case LOVERS -> {
				if (player.getHealth() < player.getMaxHealth()) {
					player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, true, false));
				}
			}
			case CHARIOT, STRENGTH, TOWER ->
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, true, false));
			case PRIESTESS ->
				player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 40, 0, true, false));
			case DEATH ->
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, true, false));
			default -> {
			}
		}
	}

	public static float damageMultiplier(Arcana arcana) {
		return switch (arcana) {
			case EMPRESS, TOWER, DEATH -> 1.15f;
			default -> 1.0f;
		};
	}

	public static float healMultiplier(Arcana arcana) {
		return switch (arcana) {
			case PRIESTESS, LOVERS -> 1.25f;
			default -> 1.0f;
		};
	}

	public static float xpMultiplier(Arcana arcana) {
		return arcana == Arcana.FOOL ? 1.20f : 1.0f;
	}
}
