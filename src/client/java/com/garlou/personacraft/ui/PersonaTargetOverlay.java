package com.garlou.personacraft.ui;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lane A (PC1 - UI & Client) Phantom Target Analysis overlay when aiming at a LivingEntity.
 */
public final class PersonaTargetOverlay {
	private static final double SCAN_RANGE = 18.0;
	private static final int BAR_W = 148;
	private static final int BAR_H = 22;

	private PersonaTargetOverlay() {
	}

	public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || mc.level == null || mc.screen != null) {
			return;
		}
		if (!PersonaHudOverlay.getSnapshot().summoned()) {
			return;
		}

		LivingEntity target = findTarget(mc);
		if (target == null) {
			return;
		}

		Font font = mc.font;
		int centerX = guiGraphics.guiWidth() / 2;
		int x = centerX - (BAR_W / 2);
		int y = (guiGraphics.guiHeight() / 2) + 18;

		guiGraphics.fill(x - 2, y - 2, x + BAR_W + 2, y + BAR_H + 2, 0xCC1B1F30);
		guiGraphics.fill(x, y, x + BAR_W, y + BAR_H, 0xDD0D0E14);
		guiGraphics.fill(x, y, x + 3, y + BAR_H, 0xFFE63946);

		String name = target.getName().getString();
		if (name.length() > 16) {
			name = name.substring(0, 15) + "…";
		}
		double dist = Math.sqrt(mc.player.distanceToSqr(target));
		String distText = String.format("%.1fm", dist);

		guiGraphics.drawString(font, name, x + 7, y + 3, 0xFFF8FAFC, true);
		guiGraphics.drawString(font, distText, x + BAR_W - font.width(distText) - 5, y + 3, 0xFFFACC15, false);

		float hp = target.getHealth();
		float maxHp = Math.max(1.0f, target.getMaxHealth());
		float ratio = Math.clamp(hp / maxHp, 0.0f, 1.0f);

		int trackX = x + 7;
		int trackY = y + 14;
		int trackW = BAR_W - 14;
		guiGraphics.fill(trackX, trackY, trackX + trackW, trackY + 4, 0xFF232634);
		guiGraphics.fill(trackX, trackY, trackX + Math.round(trackW * ratio), trackY + 4, 0xFFE63946);
	}

	private static LivingEntity findTarget(Minecraft mc) {
		Entity camera = mc.getCameraEntity();
		if (camera == null) {
			return null;
		}
		Vec3 eyePos = camera.getEyePosition(1.0f);
		Vec3 look = camera.getViewVector(1.0f);
		Vec3 endPos = eyePos.add(look.scale(SCAN_RANGE));
		AABB box = camera.getBoundingBox().expandTowards(look.scale(SCAN_RANGE)).inflate(1.0);

		EntityHitResult hit = ProjectileUtil.getEntityHitResult(
			camera,
			eyePos,
			endPos,
			box,
			entity -> !entity.isSpectator() && entity.isPickable() && entity instanceof LivingEntity,
			SCAN_RANGE * SCAN_RANGE
		);
		if (hit != null && hit.getEntity() instanceof LivingEntity living) {
			return living;
		}
		return null;
	}
}
