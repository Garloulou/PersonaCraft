package com.garlou.personacraft.entity;

import com.garlou.personacraft.item.PersonaMaskRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Handles loot drops for Shadow entities on death.
 * <p>
 * Uses the entity death event to drop the linked Persona mask directly,
 * since we cannot rely on data-driven loot tables in this mod's scope.
 */
public final class ShadowLootHandler {

	private ShadowLootHandler() {}

	public static void register() {
		// Drop the Persona mask when a Shadow dies
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(
			(entity, source) -> {
				if (!(entity instanceof ShadowEntity shadow)) return;
				String dropId = shadow.getPersonaDropId();
				if (dropId == null) return;
				PersonaMaskRegistry.get(dropId).ifPresent(mask -> {
					// 50% drop chance
					if (entity.level().random.nextFloat() < 0.5f) {
						entity.level().addFreshEntity(
							new net.minecraft.world.entity.item.ItemEntity(
								entity.level(),
								entity.getX(),
								entity.getY() + 0.5,
								entity.getZ(),
								new ItemStack(mask)
							)
						);
					}
				});
			}
		);
	}
}
