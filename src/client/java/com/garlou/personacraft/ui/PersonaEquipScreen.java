package com.garlou.personacraft.ui;

import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaRegistry;
import com.garlou.personacraft.persona.Skill;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lane A (PC1 - UI & Client) Persona Switcher / Equip Screen backed by PersonaRegistry.
 */
public class PersonaEquipScreen extends Screen {
	private static final int CARD_W = 320;
	private static final int CARD_H = 198;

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

		guiGraphics.drawString(this.font, "SWITCH PERSONA", cardLeft + 14, cardTop + 10, 0xFFF8FAFC, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, 0xFF283048);

		String activeId = PersonaHudOverlay.getSnapshot().activePersona() != null
			? PersonaHudOverlay.getSnapshot().activePersona().id()
			: "";

		int rowY = cardTop + 32;
		for (int i = 0; i < Math.min(personas.size(), 6); i++) {
			Persona p = personas.get(i);
			boolean isActive = p.id().equals(activeId);
			boolean hovered = mouseX >= cardLeft + 12 && mouseX <= cardLeft + CARD_W - 12 && mouseY >= rowY - 2 && mouseY <= rowY + 18;

			if (isActive || hovered) {
				guiGraphics.fill(cardLeft + 12, rowY - 2, cardLeft + CARD_W - 12, rowY + 18, isActive ? 0x55E63946 : 0x333A86FF);
			}

			guiGraphics.drawString(this.font, p.name().toUpperCase(), cardLeft + 18, rowY + 1, isActive ? 0xFFFACC15 : 0xFFF8FAFC, true);
			String meta = p.arcana().name() + " • LV." + p.level();
			guiGraphics.drawString(this.font, meta, cardLeft + 18, rowY + 10, 0xFF94A3B8, false);

			// Element pips for skills
			int pipX = cardLeft + CARD_W - 22;
			List<Skill> skills = p.skills();
			for (int s = skills.size() - 1; s >= 0; s--) {
				guiGraphics.fill(pipX, rowY + 4, pipX + 6, rowY + 12, PersonaHudOverlay.elementColor(skills.get(s).element()));
				pipX -= 9;
			}

			rowY += 23;
		}

		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			int rowY = cardTop + 32;
			for (int i = 0; i < Math.min(personas.size(), 6); i++) {
				if (mouseX >= cardLeft + 12 && mouseX <= cardLeft + CARD_W - 12 && mouseY >= rowY - 2 && mouseY <= rowY + 18) {
					Persona chosen = personas.get(i);
					if (PersonaHudOverlay.isLiveData() && this.minecraft != null && this.minecraft.player != null) {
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
				rowY += 23;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
