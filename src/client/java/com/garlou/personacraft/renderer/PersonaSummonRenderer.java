package com.garlou.personacraft.renderer;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Lane A (PC1 - UI & Client) Persona summon aura & visual effects.
 */
public final class PersonaSummonRenderer {
	private static int tickCounter = 0;

	private PersonaSummonRenderer() {
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.isPaused()) {
			return;
		}

		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (!snapshot.summoned()) {
			return;
		}

		tickCounter++;
		if (tickCounter % 3 != 0) {
			return;
		}

		double angle = (tickCounter * 0.25) % (Math.PI * 2.0);
		double radius = 0.85;
		double px = player.getX() + Math.cos(angle) * radius;
		double pz = player.getZ() + Math.sin(angle) * radius;
		double py = player.getY() + 0.9 + Math.sin(tickCounter * 0.15) * 0.35;

		client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 0.0, 0.02, 0.0);
		if (tickCounter % 6 == 0) {
			client.level.addParticle(
				ParticleTypes.ENCHANT,
				player.getX(),
				player.getY() + 1.4,
				player.getZ(),
				(Math.random() - 0.5) * 0.4,
				0.25,
				(Math.random() - 0.5) * 0.4
			);
		}
	}
}
