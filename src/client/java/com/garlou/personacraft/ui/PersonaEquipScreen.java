package com.garlou.personacraft.ui;

import com.garlou.personacraft.PersonaCraftClient;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaManagePayload;
import com.garlou.personacraft.persona.PersonaManagePayload.Mode;
import com.garlou.personacraft.persona.PersonaRegistry;
import com.garlou.personacraft.persona.Skill;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lane A (PC1 - UI & Client) Persona Switcher / Equip Screen backed by PersonaRegistry (2-column grid).
 */
public class PersonaEquipScreen extends Screen {
	private static final int CARD_W = 340;
	private static final int CARD_H = 214;
	private static final int COL_W = 152;
	private static final int ROW_H = 26;

	private final Screen parent;
	private final List<Persona> personas;
	private int cardLeft;
	private int cardTop;

	public PersonaEquipScreen(Screen parent) {
		super(Component.translatable("screen.personacraft.equip.title"));
		this.parent = parent;
		this.personas = new ArrayList<>(PersonaRegistry.all());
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
		guiGraphics.fill(cardLeft, cardTop, cardLeft + 4, cardTop + CARD_H, 0xFFE63946);

		String headerTitle = this.title.getString().toUpperCase() + " (" + personas.size() + ")";
		guiGraphics.drawString(this.font, headerTitle, cardLeft + 14, cardTop + 10, 0xFFF8FAFC, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, 0xFF283048);

		String activeId = PersonaHudOverlay.getSnapshot().activePersona() != null
			? PersonaHudOverlay.getSnapshot().activePersona().id()
			: "";

		Persona hoveredPersona = null;
		for (int i = 0; i < Math.min(personas.size(), 10); i++) {
			Persona p = personas.get(i);
			int col = i % 2;
			int row = i / 2;
			int cellX = cardLeft + 14 + col * (COL_W + 8);
			int cellY = cardTop + 30 + row * (ROW_H + 3);

			boolean isActive = p.id().equals(activeId);
			boolean hovered = mouseX >= cellX && mouseX <= cellX + COL_W && mouseY >= cellY && mouseY <= cellY + ROW_H;
			if (hovered) {
				hoveredPersona = p;
			}

			guiGraphics.fill(cellX, cellY, cellX + COL_W, cellY + ROW_H, isActive ? 0x55E63946 : (hovered ? 0x333A86FF : 0x44181B28));
			if (isActive) {
				guiGraphics.fill(cellX, cellY, cellX + 2, cellY + ROW_H, 0xFFE63946);
			}

			guiGraphics.drawString(this.font, p.name().toUpperCase(), cellX + 6, cellY + 4, isActive ? 0xFFFACC15 : 0xFFF8FAFC, true);
			guiGraphics.drawString(this.font, p.arcana().name() + " LV." + p.level(), cellX + 6, cellY + 15, 0xFF94A3B8, false);
			if (isActive) {
				guiGraphics.drawString(this.font, "ACTIVE", cellX + COL_W - this.font.width("ACTIVE") - 6, cellY + 15, 0xFFFACC15, false);
			}

			int pipX = cellX + COL_W - 10;
			List<Skill> skills = p.skills();
			for (int s = skills.size() - 1; s >= 0; s--) {
				guiGraphics.fill(pipX, cellY + 5, pipX + 4, cellY + 12, PersonaHudOverlay.elementColor(skills.get(s).element()));
				pipX -= 6;
			}
		}

		if (hoveredPersona != null) {
			StringBuilder sb = new StringBuilder("HP ")
				.append(hoveredPersona.maxHp())
				.append(" / SP ")
				.append(hoveredPersona.maxSp())
				.append(" | ");
			for (int s = 0; s < hoveredPersona.skills().size(); s++) {
				if (s > 0) {
					sb.append(" • ");
				}
				sb.append(hoveredPersona.skills().get(s).name());
			}
			String info = this.font.plainSubstrByWidth(sb.toString(), CARD_W - 106);
			if (info.length() < sb.length() && info.length() > 1) {
				info = info.substring(0, info.length() - 1) + "…";
			}
			guiGraphics.drawString(this.font, info, cardLeft + 14, cardTop + CARD_H - 22, 0xFF38BDF8, false);
		} else {
			guiGraphics.drawString(this.font, "Hover a Persona to inspect stats & skills", cardLeft + 14, cardTop + CARD_H - 22, 0xFF64748B, false);
		}

		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			for (int i = 0; i < Math.min(personas.size(), 10); i++) {
				int col = i % 2;
				int row = i / 2;
				int cellX = cardLeft + 14 + col * (COL_W + 8);
				int cellY = cardTop + 30 + row * (ROW_H + 3);
				if (mouseX >= cellX && mouseX <= cellX + COL_W && mouseY >= cellY && mouseY <= cellY + ROW_H) {
					Persona chosen = personas.get(i);
					if (ClientPlayNetworking.canSend(PersonaManagePayload.TYPE)) {
						ClientPlayNetworking.send(new PersonaManagePayload(Mode.EQUIP, chosen.id(), ""));
					} else if (PersonaHudOverlay.isLiveData() && this.minecraft != null && this.minecraft.player != null) {
						this.minecraft.player.connection.sendCommand("persona equip " + chosen.id());
					} else {
						PersonaHudOverlay.setDemoPersona(chosen);
					}
					PersonaToastOverlay.push("PERSONA EQUIPPED", chosen.name(), 0xFF3A86FF);
					if (this.minecraft != null) {
						this.minecraft.setScreen(this.parent);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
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
