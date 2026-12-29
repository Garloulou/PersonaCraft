package com.garlou.personacraft.ui;

import com.garlou.personacraft.PersonaCraftClient;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaFusionRegistry;
import com.garlou.personacraft.persona.PersonaFusionRegistry.FusionRecipe;
import com.garlou.personacraft.persona.PersonaManagePayload;
import com.garlou.personacraft.persona.PersonaManagePayload.Mode;
import com.garlou.personacraft.persona.PersonaRegistry;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Lane A (PC1 - UI & Client) Velvet Room Fusion Screen backed by PersonaFusionRegistry.
 */
public class VelvetFusionScreen extends Screen {
	private static final int CARD_W = 330;
	private static final int CARD_H = 216;

	private final Screen parent;
	private final List<FusionRecipe> recipes;
	private int cardLeft;
	private int cardTop;

	public VelvetFusionScreen(Screen parent) {
		super(Component.translatable("screen.personacraft.fusion.title"));
		this.parent = parent;
		this.recipes = new ArrayList<>();
		PersonaFusionRegistry.allRecipes().forEach(this.recipes::add);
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

		String headerTitle = this.title.getString().toUpperCase() + " (" + recipes.size() + ")";
		guiGraphics.drawString(this.font, headerTitle, cardLeft + 14, cardTop + 10, 0xFFF8FAFC, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, 0xFF283048);

		String activeId = PersonaHudOverlay.getSnapshot().activePersona() != null
			? PersonaHudOverlay.getSnapshot().activePersona().id()
			: "";
		Persona hoveredResult = null;
		int rowY = cardTop + 30;
		for (int i = 0; i < Math.min(recipes.size(), 8); i++) {
			FusionRecipe recipe = recipes.get(i);
			boolean hovered = mouseX >= cardLeft + 12 && mouseX <= cardLeft + CARD_W - 12 && mouseY >= rowY - 1 && mouseY <= rowY + 15;
			String first = PersonaRegistry.get(recipe.firstId()).map(Persona::name).orElse(recipe.firstId());
			String second = PersonaRegistry.get(recipe.secondId()).map(Persona::name).orElse(recipe.secondId());
			Persona result = PersonaRegistry.get(recipe.resultId()).orElse(null);
			boolean isActiveResult = result != null && result.id().equals(activeId);
			guiGraphics.fill(cardLeft + 12, rowY - 1, cardLeft + CARD_W - 12, rowY + 15, isActiveResult ? 0x44E63946 : (hovered ? 0x443A86FF : 0x44181B28));
			if (isActiveResult) {
				guiGraphics.fill(cardLeft + 12, rowY - 1, cardLeft + 14, rowY + 15, 0xFFFACC15);
			}
			if (hovered && result != null) {
				hoveredResult = result;
			}
			String resultName = result != null ? result.name() : recipe.resultId();

			guiGraphics.drawString(this.font, first + " + " + second, cardLeft + 18, rowY + 3, 0xFFE2E8F0, false);
			String arrowResult = "-> " + resultName.toUpperCase() + (result != null ? " (LV." + result.level() + ")" : "");
			int resultW = this.font.width(arrowResult);
			if (result != null && !result.skills().isEmpty()) {
				int pipX = cardLeft + CARD_W - resultW - 26;
				guiGraphics.fill(pipX, rowY + 2, pipX + 4, rowY + 12, PersonaHudOverlay.elementColor(result.skills().get(0).element()));
			}
			guiGraphics.drawString(this.font, arrowResult, cardLeft + CARD_W - resultW - 18, rowY + 3, 0xFFFACC15, true);

			rowY += 19;
		}

		if (hoveredResult != null) {
			StringBuilder sb = new StringBuilder(hoveredResult.arcana().name()).append(": ");
			for (int s = 0; s < hoveredResult.skills().size(); s++) {
				if (s > 0) {
					sb.append(" • ");
				}
				sb.append(hoveredResult.skills().get(s).name());
			}
			String info = this.font.plainSubstrByWidth(sb.toString(), CARD_W - 106);
			if (info.length() < sb.length() && info.length() > 1) {
				info = info.substring(0, info.length() - 1) + "…";
			}
			guiGraphics.drawString(this.font, info, cardLeft + 14, cardTop + CARD_H - 22, 0xFF38BDF8, false);
		} else {
			guiGraphics.drawString(this.font, "Click a recipe to execute Velvet Fusion", cardLeft + 14, cardTop + CARD_H - 22, 0xFF94A3B8, false);
		}
		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			int rowY = cardTop + 30;
			for (int i = 0; i < Math.min(recipes.size(), 8); i++) {
				if (mouseX >= cardLeft + 12 && mouseX <= cardLeft + CARD_W - 12 && mouseY >= rowY - 1 && mouseY <= rowY + 15) {
					FusionRecipe recipe = recipes.get(i);
					if (ClientPlayNetworking.canSend(PersonaManagePayload.TYPE)) {
						ClientPlayNetworking.send(new PersonaManagePayload(Mode.FUSE, recipe.firstId(), recipe.secondId()));
					} else if (PersonaHudOverlay.isLiveData() && this.minecraft != null && this.minecraft.player != null) {
						this.minecraft.player.connection.sendCommand("persona fuse " + recipe.firstId() + " " + recipe.secondId());
					} else {
						PersonaRegistry.get(recipe.resultId()).ifPresent(result -> {
							PersonaHudOverlay.setDemoPersona(result);
							PersonaToastOverlay.push("VELVET FUSION!", result.name(), 0xFF3A86FF);
						});
					}
					if (this.minecraft != null && this.minecraft.player != null) {
						this.minecraft.player.playSound(SoundEvents.ANVIL_USE, 0.5f, 1.3f);
						this.minecraft.setScreen(this.parent);
					}
					return true;
				}
				rowY += 19;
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
