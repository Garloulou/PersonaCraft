package com.garlou.personacraft.ui;

import com.garlou.personacraft.PersonaCraftClient;
import com.garlou.personacraft.persona.Arcana;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.PersonaEvolutionRegistry;
import com.garlou.personacraft.persona.PersonaRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lane A (PC1 - UI & Client) Velvet Compendium showing Elements, Shadow Bestiary, and Awakenings.
 */
public class PersonaCompendiumScreen extends Screen {
	private static final int CARD_W = 356;
	private static final int CARD_H = 200;

	private final Screen parent;
	private int cardLeft;
	private int cardTop;
	private int tabIndex = 0; // 0 = Elements/Arcana, 1 = Bestiary, 2 = Awakenings/Trials

	public PersonaCompendiumScreen(Screen parent) {
		super(Component.translatable("screen.personacraft.compendium.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.cardLeft = (this.width - CARD_W) / 2;
		this.cardTop = (this.height - CARD_H) / 2;

		this.addRenderableWidget(
			Button.builder(nextTabLabel(), btn -> {
				this.tabIndex = (this.tabIndex + 1) % 3;
				btn.setMessage(nextTabLabel());
			})
				.bounds(cardLeft + CARD_W - 156, cardTop + CARD_H - 28, 66, 20)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("gui.back"), btn -> this.minecraft.setScreen(this.parent))
				.bounds(cardLeft + CARD_W - 84, cardTop + CARD_H - 28, 70, 20)
				.build()
		);
	}

	private Component nextTabLabel() {
		return switch (this.tabIndex) {
			case 0 -> Component.translatable("screen.personacraft.compendium.tab.bestiary");
			case 1 -> Component.translatable("screen.personacraft.compendium.tab.awakenings");
			default -> Component.translatable("screen.personacraft.compendium.tab.elements");
		};
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		guiGraphics.fill(0, 0, this.width, this.height, 0xAA07080D);
		guiGraphics.fill(cardLeft - 2, cardTop - 2, cardLeft + CARD_W + 2, cardTop + CARD_H + 2, 0xFF283048);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + CARD_W, cardTop + CARD_H, 0xEE0D0F18);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + 4, cardTop + CARD_H, 0xFF3A86FF);

		String currentTab = switch (this.tabIndex) {
			case 1 -> Component.translatable("screen.personacraft.compendium.tab.bestiary").getString();
			case 2 -> Component.translatable("screen.personacraft.compendium.tab.awakenings").getString();
			default -> Component.translatable("screen.personacraft.compendium.tab.elements").getString();
		};
		String title = this.title.getString().toUpperCase() + " — " + currentTab.toUpperCase();
		guiGraphics.drawString(this.font, title, cardLeft + 14, cardTop + 10, 0xFFF8FAFC, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, 0xFF283048);

		switch (this.tabIndex) {
			case 1 -> renderBestiary(guiGraphics);
			case 2 -> renderAwakenings(guiGraphics);
			default -> renderElementsAndArcana(guiGraphics);
		}

		// Technicals & Controls quick reference (bounded left of Next Tab button)
		int maxFooterW = CARD_W - 176;
		String techText = this.font.plainSubstrByWidth("TECH: FIRE->NUCLEAR | GLOW/LEV->PSYCHIC", maxFooterW);
		String keysText = this.font.plainSubstrByWidth("[G] Summon [R] Skill [C] Cast [X] AllOut [B] Baton", maxFooterW);
		guiGraphics.drawString(this.font, techText, cardLeft + 14, cardTop + CARD_H - 26, 0xFFFACC15, false);
		guiGraphics.drawString(this.font, keysText, cardLeft + 14, cardTop + CARD_H - 16, 0xFF64748B, false);

		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	private void renderElementsAndArcana(GuiGraphics guiGraphics) {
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
	}

	private void renderBestiary(GuiGraphics guiGraphics) {
		int y = cardTop + 32;
		drawBestiaryRow(guiGraphics, y, "SHADOW BERITH", "WEAK: ICE, BLESS | RES: FIRE | NULL: CURSE", "Drop: Arsene Mask", 0xFFE63946);
		y += 26;
		drawBestiaryRow(guiGraphics, y, "SHADOW AIGLE", "WEAK: ELECTRIC | RES: WIND | NULL: PHYS", "Drop: Pixie Mask", 0xFF4ADE80);
		y += 26;
		drawBestiaryRow(guiGraphics, y, "BLACK OOZE SHADOW", "WEAK: BLESS, PSY | ABSORB: CURSE | NULL: ELEC", "Drop: Orpheus Mask", 0xFFA855F7);
		y += 26;
		drawBestiaryRow(guiGraphics, y, "THE REAPER (BOSS)", "WEAK: BLESS | RES: PHYS, CURSE | 250 HP", "Drop: Mask + Cards + XP", 0xFFFACC15);
		y += 28;
		guiGraphics.drawString(this.font, "VANILLA TRAITS: Undead (WK Bless/Fire) • Nether (WK Ice)", cardLeft + 14, y, 0xFF94A3B8, false);
		guiGraphics.drawString(this.font, "Aquatic (WK Electric) • Arthropods (WK Fire/Wind)", cardLeft + 14, y + 11, 0xFF94A3B8, false);
	}

	private void renderAwakenings(GuiGraphics guiGraphics) {
		int y = cardTop + 32;
		guiGraphics.drawString(this.font, "SECOND AWAKENING (LV." + PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL + "+)", cardLeft + 14, y, 0xFFFACC15, false);
		y += 13;
		String activeId = PersonaHudOverlay.getSnapshot().activePersona() != null
			? PersonaHudOverlay.getSnapshot().activePersona().id()
			: "";
		String[] paths = {"arsene", "orpheus", "johanna", "izanagi"};
		for (String baseId : paths) {
			String baseName = PersonaRegistry.get(baseId).map(p -> p.name()).orElse(baseId);
			String evoName = PersonaEvolutionRegistry.getAwakenedForm(baseId).map(p -> p.name()).orElse("?");
			boolean isCurrent = baseId.equals(activeId);
			guiGraphics.drawString(this.font, baseName + "  ->  " + evoName.toUpperCase(), cardLeft + 20, y, isCurrent ? 0xFFFACC15 : 0xFFE2E8F0, isCurrent);
			y += 12;
		}
		y += 6;
		guiGraphics.drawString(this.font, "CONFIDANT RANKS (1-10)", cardLeft + 14, y, 0xFF38BDF8, false);
		guiGraphics.drawString(this.font, "Defeating Shadows raises Arcana Rank for Arcana Burst XP.", cardLeft + 20, y + 12, 0xFF94A3B8, false);
		y += 28;
		guiGraphics.drawString(this.font, "VELVET CHALLENGE TRIAL (3 WAVES)", cardLeft + 14, y, 0xFFE63946, false);
		guiGraphics.drawString(this.font, "Use Velvet Key or /persona challenge start -> +300 XP + Loot", cardLeft + 20, y + 12, 0xFF94A3B8, false);
	}

	private void drawBestiaryRow(GuiGraphics guiGraphics, int y, String title, String affinities, String drop, int accent) {
		guiGraphics.fill(cardLeft + 14, y, cardLeft + CARD_W - 14, y + 22, 0x44181B28);
		guiGraphics.fill(cardLeft + 14, y, cardLeft + 17, y + 22, accent);
		guiGraphics.drawString(this.font, title, cardLeft + 22, y + 2, accent, true);
		guiGraphics.drawString(this.font, drop, cardLeft + CARD_W - this.font.width(drop) - 18, y + 2, 0xFF38BDF8, false);
		guiGraphics.drawString(this.font, affinities, cardLeft + 22, y + 12, 0xFFE2E8F0, false);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (PersonaCraftClient.isOpenMenuKey(keyCode, scanCode)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
