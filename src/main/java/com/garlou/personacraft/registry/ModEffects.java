package com.garlou.personacraft.registry;

import com.garlou.personacraft.PersonaCraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class ModEffects {
	public static final Holder<MobEffect> STAGGERED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
		PersonaCraft.id("staggered"), new MobEffect(MobEffectCategory.HARMFUL, 0xE8B04A, ParticleTypes.ENCHANTED_HIT) {
		});

	private ModEffects() {
	}

	public static void register() {
	}
}
