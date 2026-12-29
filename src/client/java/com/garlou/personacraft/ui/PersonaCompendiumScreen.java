package com.garlou.personacraft.ui;

import com.garlou.personacraft.persona.Arcana;
import com.garlou.personacraft.persona.Element;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lane A (PC1 - UI & Client) Velvet Compendium showing all Elements and Arcana.
 */
public class PersonaCompendiumScreen extends Screen {
	private static final int CARD_W = 330;
	private static final int CARD_H = 200;

	private final Screen parent;
	private int cardLeft;
	private int cardTop;

	public PersonaCompendiumScreen(Screen parent) {
		super(Component.translatable("screen.personacraft.compendium.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.cardLeft = (this.width - CARD_W) / 2;
		this.cardTop = (this.height - CARD_H) / 2;

		this.addRenderableWidget(
			Button.builder(Component.translatable("gui.back"), btn -> this.minecraft.setScreen(this.parent))
				.bounds(cardLeft + CARD_W - 84, cardTop + CARD_H - 28, 70, 20)
				.build()
		);
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		guiGraphics.fill(0, 0, this.width, this.height, 0xAA07080D);
		guiGraphics.fill(cardLeft - 2, cardTop - 2, cardLeft + CARD_W + 2, cardTop + CARD_H + 2, 0xFF283048);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + CARD_W, cardTop + CARD_H, 0xEE0D0F18);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + 4, cardTop + CARD_H, 0xFF3A86FF);

		guiGraphics.drawString(this.font, "VELVET COMPENDIUM — ELEMENTS & ARCANA", cardLeft + 14, cardTop + 10, 0xFFF8FAFC, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, 0xFF283048);

		// Elements section (3 columns x 4 rows)
		guiGraphics.drawString(this.font, "ELEMENTS (12)", cardLeft + 14, cardTop + 30, 0xFFFACC15, false);
		Element[] elements = Element.values();
		for (int i = 0; i < elements.length; i++) {
			int col = i % 3;
			int row = i / 3;
			int ex = cardLeft + 14 + col * 102;
			int ey = cardTop + 43 + row * 14;
			int color = PersonaHudOverlay.elementColor(elements[i]);
			guiGraphics.fill(ex, ey + 1, ex + 5, ey + 9, color);
			guiGraphics.drawString(this.font, elements[i].name(), ex + 9, ey + 1, 0xFFE2E8F0, false);
		}

		// Arcana section (4 columns)
		int arcanaTitleY = cardTop + 102;
		guiGraphics.drawString(this.font, "MAJOR ARCANA (22)", cardLeft + 14, arcanaTitleY, 0xFF38BDF8, false);
		Arcana[] arcanas = Arcana.values();
		for (int i = 0; i < arcanas.length; i++) {
			int col = i % 4;
			int row = i / 4;
			int ax = cardLeft + 14 + col * 78;
			int ay = arcanaTitleY + 12 + row * 10;
			guiGraphics.drawString(this.font, arcanas[i].name(), ax, ay, 0xFF94A3B8, false);
		}

		// Technicals & Controls quick reference
		guiGraphics.drawString(this.font, "TECH: FIRE->NUCLEAR | GLOW/LEV->PSYCHIC", cardLeft + 14, cardTop + CARD_H - 26, 0xFFFACC15, false);
		guiGraphics.drawString(this.font, "[G] Summon [R] Skill [C] Cast [X] AllOut [B] Baton", cardLeft + 14, cardTop + CARD_H - 16, 0xFF64748B, false);

		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
