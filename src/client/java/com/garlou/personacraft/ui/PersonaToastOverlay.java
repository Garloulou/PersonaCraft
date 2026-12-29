package com.garlou.personacraft.ui;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Lane A (PC1 - UI & Client) Persona callout toast overlay (WEAK!, CRITICAL!, LEVEL UP!, SUMMONED!).
 */
public final class PersonaToastOverlay {
	private static final long DURATION_MS = 2200L;
	private static final int BOX_WIDTH = 176;
	private static final int BOX_HEIGHT = 28;

	private static String activeTitle = "";
	private static String activeSubtitle = "";
	private static int activeAccent = 0xFFE63946;
	private static long shownAtMs = 0L;

	private PersonaToastOverlay() {
	}

	public static void push(String title, String subtitle, int accentColor) {
		activeTitle = title != null ? title : "";
		activeSubtitle = subtitle != null ? subtitle : "";
		activeAccent = accentColor;
		shownAtMs = System.currentTimeMillis();
	}

	public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || activeTitle.isEmpty()) {
			return;
		}

		long elapsed = System.currentTimeMillis() - shownAtMs;
		if (elapsed < 0 || elapsed > DURATION_MS) {
			activeTitle = "";
			return;
		}

		Font font = mc.font;
		int textW = Math.max(font.width(activeTitle), font.width(activeSubtitle));
		int boxWidth = Math.max(BOX_WIDTH, textW + 20);
		int centerX = guiGraphics.guiWidth() / 2;
		int x = centerX - (boxWidth / 2);
		int slideOffset = 0;
		if (elapsed < 140L) {
			slideOffset = (int) ((140L - elapsed) / 8L);
		} else if (elapsed > DURATION_MS - 180L) {
			slideOffset = (int) ((elapsed - (DURATION_MS - 180L)) / 6L);
		}
		int y = 14 - slideOffset;

		guiGraphics.fill(x - 2, y - 2, x + boxWidth + 2, y + BOX_HEIGHT + 2, 0xCC181B28);
		guiGraphics.fill(x, y, x + boxWidth, y + BOX_HEIGHT, 0xEE0B0D14);
		guiGraphics.fill(x, y, x + 4, y + BOX_HEIGHT, activeAccent);
		guiGraphics.fill(x + boxWidth - 2, y, x + boxWidth, y + BOX_HEIGHT, activeAccent);

		float remainingRatio = Math.clamp(1.0f - ((float) elapsed / DURATION_MS), 0.0f, 1.0f);
		int progressW = Math.round((boxWidth - 6) * remainingRatio);
		if (progressW > 0) {
			guiGraphics.fill(x + 4, y + BOX_HEIGHT - 2, x + 4 + progressW, y + BOX_HEIGHT, activeAccent);
		}

		guiGraphics.drawString(font, activeTitle, x + 10, y + 5, 0xFFFACC15, true);
		if (!activeSubtitle.isEmpty()) {
			guiGraphics.drawString(font, activeSubtitle, x + 10, y + 16, 0xFFE2E8F0, false);
		}
	}
}
