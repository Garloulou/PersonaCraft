package com.garlou.personacraft.ui;

import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Lane A (PC1 - UI & Client) Phantom-style Skill Cut-In banner overlay.
 */
public final class PersonaCutInOverlay {
	private static final long DURATION_MS = 950L;

	private static String personaLabel = "";
	private static String skillLabel = "";
	private static String badgeLabel = "";
	private static int accentColor = 0xFFE63946;
	private static long triggeredAtMs = 0L;

	private PersonaCutInOverlay() {
	}

	public static void trigger(PersonaData persona, SkillData skill) {
		if (persona == null || skill == null) {
			return;
		}
		personaLabel = persona.displayName().toUpperCase();
		skillLabel = skill.displayName().toUpperCase() + "!";
		badgeLabel = skill.element().name() + " • " + skill.spCost() + " SP";
		accentColor = PersonaHudOverlay.elementColor(skill.element());
		triggeredAtMs = System.currentTimeMillis();
	}

	public static void triggerAllOutAttack(PersonaData persona) {
		personaLabel = persona != null ? persona.displayName().toUpperCase() : "PHANTOM THIEVES";
		skillLabel = "ALL-OUT ATTACK!!";
		badgeLabel = "FINISHER";
		accentColor = 0xFFE63946;
		triggeredAtMs = System.currentTimeMillis();
	}

	public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || skillLabel.isEmpty()) {
			return;
		}

		long elapsed = System.currentTimeMillis() - triggeredAtMs;
		if (elapsed < 0 || elapsed > DURATION_MS) {
			skillLabel = "";
			return;
		}

		int screenW = guiGraphics.guiWidth();
		int bandY = guiGraphics.guiHeight() - 78;
		int bandH = 26;

		// Slide in quickly from left, hold, then slide out right
		float progress = (float) elapsed / DURATION_MS;
		int xOffset = 0;
		if (progress < 0.15f) {
			xOffset = (int) ((1.0f - (progress / 0.15f)) * -screenW);
		} else if (progress > 0.80f) {
			xOffset = (int) (((progress - 0.80f) / 0.20f) * screenW);
		}

		int borderAccent = accentColor;
		if ("FINISHER".equals(badgeLabel) && ((elapsed / 110L) % 2L) == 0L) {
			borderAccent = 0xFFFACC15;
		}
		guiGraphics.fill(xOffset, bandY - 2, xOffset + screenW, bandY + bandH + 2, borderAccent);
		guiGraphics.fill(xOffset, bandY, xOffset + screenW, bandY + bandH, 0xEE090B12);
		guiGraphics.fill(xOffset, bandY, xOffset + 8, bandY + bandH, borderAccent);
		guiGraphics.fill(xOffset + screenW - 8, bandY, xOffset + screenW, bandY + bandH, borderAccent);

		Font font = mc.font;
		guiGraphics.drawString(font, personaLabel, xOffset + 18, bandY + 4, 0xFF94A3B8, false);
		guiGraphics.drawString(font, skillLabel, xOffset + 18, bandY + 14, 0xFFFACC15, true);
		if (!badgeLabel.isEmpty()) {
			guiGraphics.drawString(font, badgeLabel, xOffset + screenW - font.width(badgeLabel) - 18, bandY + 9, accentColor, true);
		}
	}
}
