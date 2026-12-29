package com.garlou.personacraft.ui;

import com.garlou.personacraft.combat.ElementalAffinity;
import com.garlou.personacraft.combat.ElementalAffinity.Affinity;
import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.entity.ShadowEntity;
import com.garlou.personacraft.persona.Element;
import java.util.ArrayList;
import java.util.List;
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
 * Lane A (PC1 - UI & Client) Phantom Target Analysis overlay with ElementalAffinity weakness scanner.
 */
public final class PersonaTargetOverlay {
	private static final double SCAN_RANGE = 18.0;
	private static final int BAR_W = 156;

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

		List<Element> weaknesses = new ArrayList<>();
		for (Element element : Element.values()) {
			Affinity aff = (target instanceof ShadowEntity shadow)
				? shadow.getAffinity(element)
				: ElementalAffinity.evaluate(target, element);
			if (aff == Affinity.WEAK) {
				weaknesses.add(element);
				if (weaknesses.size() >= 3) {
					break;
				}
			}
		}

		boolean isReaper = target.hasCustomName() && target.getCustomName().getString().contains("Reaper");
		boolean isShadow = isReaper || target instanceof ShadowEntity || (target.hasCustomName() && target.getCustomName().getString().contains("Shadow"));
		int accent = isReaper ? 0xFFFACC15 : (isShadow ? 0xFFA855F7 : 0xFFE63946);

		if (isReaper && !weaknesses.contains(Element.BLESS)) {
			weaknesses.add(0, Element.BLESS);
		}

		String selectedAffTag = "";
		int selectedAffColor = 0xFFE2E8F0;
		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (snapshot.activePersona() != null && !snapshot.activePersona().skills().isEmpty()) {
			int idx = Math.clamp(snapshot.selectedSkillIndex(), 0, snapshot.activePersona().skills().size() - 1);
			SkillData selected = snapshot.activePersona().skills().get(idx);
			Affinity aff = isReaper && selected.element() == Element.BLESS
				? Affinity.WEAK
				: ((target instanceof ShadowEntity shadow)
					? shadow.getAffinity(selected.element())
					: ElementalAffinity.evaluate(target, selected.element()));
			boolean isTech = ElementalAffinity.isTechnical(target, selected.element());
			if (aff == Affinity.WEAK && isTech) {
				selectedAffTag = "TECH+WK!";
				selectedAffColor = 0xFF22D3EE;
			} else if (isTech && aff != Affinity.NULL && aff != Affinity.REPEL && aff != Affinity.ABSORB) {
				selectedAffTag = "TECH!";
				selectedAffColor = 0xFF22D3EE;
			} else if (aff == Affinity.WEAK) {
				selectedAffTag = "WEAK!";
				selectedAffColor = 0xFFFACC15;
			} else if (aff == Affinity.RESIST) {
				selectedAffTag = "RESIST";
				selectedAffColor = 0xFF94A3B8;
			} else if (aff == Affinity.NULL) {
				selectedAffTag = "NULL!";
				selectedAffColor = 0xFFE63946;
			} else if (aff == Affinity.REPEL) {
				selectedAffTag = "REPEL!";
				selectedAffColor = 0xFFF472B6;
			} else if (aff == Affinity.ABSORB) {
				selectedAffTag = "ABSORB";
				selectedAffColor = 0xFF4ADE80;
			}
		}

		String maskDrop = "";
		if (target instanceof ShadowEntity shadow && shadow.getPersonaDropId() != null) {
			maskDrop = "Drop: " + shadow.getPersonaDropId().replace('_', ' ').toUpperCase() + " Mask";
		}

		boolean hasAffRow = !weaknesses.isEmpty() || !selectedAffTag.isEmpty();
		int barH = (hasAffRow ? 33 : 22) + (maskDrop.isEmpty() ? 0 : 11);
		Font font = mc.font;
		int weakRowW = 14;
		if (!weaknesses.isEmpty()) {
			weakRowW += font.width("WEAK: ") + 2;
			for (Element weak : weaknesses) {
				String shortName = weak.name().substring(0, Math.min(3, weak.name().length()));
				weakRowW += font.width(shortName) + 10;
			}
		}
		if (!selectedAffTag.isEmpty()) {
			weakRowW += font.width(selectedAffTag) + 12;
		}
		String name = target.getName().getString();
		if (name.length() > 16) {
			name = name.substring(0, 15) + "…";
		}
		String statusTag = target.isOnFire()
			? " [BURN]"
			: (target.isCurrentlyGlowing() ? " [GLOW]" : (target.getTicksFrozen() > 0 ? " [FROST]" : ""));
		float hp = target.getHealth();
		float maxHp = Math.max(1.0f, target.getMaxHealth());
		double dist = Math.sqrt(mc.player.distanceToSqr(target));
		String hpAndDist = (int) Math.ceil(hp) + "/" + (int) Math.ceil(maxHp) + " • " + String.format("%.1fm", dist);

		int maskW = maskDrop.isEmpty() ? 0 : font.width(maskDrop) + 16;
		int headerW = font.width(name) + font.width(statusTag) + font.width(hpAndDist) + 22;
		int barW = Math.max(BAR_W, Math.max(headerW, Math.max(maskW, weakRowW)));
		int centerX = guiGraphics.guiWidth() / 2;
		int x = centerX - (barW / 2);
		int y = (guiGraphics.guiHeight() / 2) + 18;

		guiGraphics.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xCC1B1F30);
		guiGraphics.fill(x, y, x + barW, y + barH, 0xDD0D0E14);
		guiGraphics.fill(x, y, x + 3, y + barH, accent);

		guiGraphics.drawString(font, name, x + 7, y + 3, 0xFFF8FAFC, true);
		if (!statusTag.isEmpty()) {
			guiGraphics.drawString(font, statusTag, x + 7 + font.width(name), y + 3, 0xFF22D3EE, false);
		}
		guiGraphics.drawString(font, hpAndDist, x + barW - font.width(hpAndDist) - 5, y + 3, 0xFFFACC15, false);

		float ratio = Math.clamp(hp / maxHp, 0.0f, 1.0f);

		int trackX = x + 7;
		int trackY = y + 14;
		int trackW = barW - 14;
		guiGraphics.fill(trackX, trackY, trackX + trackW, trackY + 4, 0xFF232634);
		guiGraphics.fill(trackX, trackY, trackX + Math.round(trackW * ratio), trackY + 4, 0xFFE63946);

		if (!weaknesses.isEmpty()) {
			int wx = x + 7;
			int wy = y + 22;
			guiGraphics.drawString(font, "WEAK:", wx, wy, 0xFFFACC15, false);
			wx += font.width("WEAK: ") + 2;
			for (Element weak : weaknesses) {
				guiGraphics.fill(wx, wy + 1, wx + 4, wy + 7, PersonaHudOverlay.elementColor(weak));
				String shortName = weak.name().substring(0, Math.min(3, weak.name().length()));
				guiGraphics.drawString(font, shortName, wx + 6, wy, 0xFFE2E8F0, false);
				wx += font.width(shortName) + 10;
			}
		}
		if (!selectedAffTag.isEmpty()) {
			int wy = y + 22;
			guiGraphics.drawString(font, selectedAffTag, x + barW - font.width(selectedAffTag) - 5, wy, selectedAffColor, true);
		}
		if (!maskDrop.isEmpty()) {
			int dy = y + (hasAffRow ? 33 : 22);
			guiGraphics.drawString(font, maskDrop, x + 7, dy, 0xFF38BDF8, false);
		}
	}

	public static LivingEntity findTarget(Minecraft mc) {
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

	public static int affinityRgb(LivingEntity target, HudSnapshot snapshot) {
		if (target == null || snapshot == null || snapshot.activePersona() == null || snapshot.activePersona().skills().isEmpty()) {
			return 0xFF3A86FF;
		}
		int idx = Math.clamp(snapshot.selectedSkillIndex(), 0, snapshot.activePersona().skills().size() - 1);
		Element elem = snapshot.activePersona().skills().get(idx).element();
		boolean isReaper = target.hasCustomName() && target.getCustomName().getString().contains("Reaper");
		Affinity aff = isReaper && elem == Element.BLESS
			? Affinity.WEAK
			: ((target instanceof ShadowEntity shadow)
				? shadow.getAffinity(elem)
				: ElementalAffinity.evaluate(target, elem));
		if (ElementalAffinity.isTechnical(target, elem) && aff != Affinity.NULL && aff != Affinity.REPEL && aff != Affinity.ABSORB) {
			return 0xFF22D3EE;
		}
		return switch (aff) {
			case WEAK -> 0xFFFACC15;
			case REPEL -> 0xFFF472B6;
			case ABSORB -> 0xFF4ADE80;
			case NULL -> 0xFFE63946;
			case RESIST -> 0xFF94A3B8;
			case NORMAL -> 0xFF3A86FF;
		};
	}
}
