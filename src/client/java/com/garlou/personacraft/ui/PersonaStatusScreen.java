package com.garlou.personacraft.ui;

import com.garlou.personacraft.PersonaCraftClient;
import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.persona.PersonaActionPayload;
import com.garlou.personacraft.persona.PersonaEvolutionRegistry;
import com.garlou.personacraft.persona.SkillRegistry;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Lane A (PC1 - UI & Client) Velvet Room / Persona Status & Skill Deck Screen.
 */
public class PersonaStatusScreen extends Screen {
	private static final int CARD_W = 300;
	private static final int CARD_H = 204;
	private static final int COLOR_BG_OVERLAY = 0xAA07080D;
	private static final int COLOR_CARD_BG = 0xEE0D0F18;
	private static final int COLOR_BORDER = 0xFF283048;
	private static final int COLOR_CRIMSON = 0xFFE63946;
	private static final int COLOR_VELVET = 0xFF3A86FF;
	private static final int COLOR_GOLD = 0xFFFACC15;
	private static final int COLOR_TEXT = 0xFFF8FAFC;
	private static final int COLOR_MUTED = 0xFF94A3B8;

	private int cardLeft;
	private int cardTop;

	public PersonaStatusScreen() {
		super(Component.translatable("screen.personacraft.status.title"));
	}

	@Override
	protected void init() {
		this.cardLeft = (this.width - CARD_W) / 2;
		this.cardTop = (this.height - CARD_H) / 2;

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.restore"), btn -> {
				if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
					ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.RESTORE, 0));
				}
				if (this.minecraft != null && this.minecraft.player != null) {
					this.minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 1.35f);
				}
			})
				.bounds(cardLeft + 14, cardTop + 154, 52, 16)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.awaken"), btn -> {
				if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
					ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.AWAKEN, 0));
				} else {
					PersonaToastOverlay.push("AWAKENING", "Requires Level 10+ on Server", 0xFFFACC15);
				}
				if (this.minecraft != null && this.minecraft.player != null) {
					this.minecraft.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.45f, 1.2f);
				}
			})
				.bounds(cardLeft + 70, cardTop + 154, 56, 16)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.trial"), btn -> {
				if (this.minecraft != null && this.minecraft.player != null) {
					this.minecraft.player.connection.sendCommand("persona challenge start");
					this.onClose();
				}
			})
				.bounds(cardLeft + 148, cardTop + 154, 64, 16)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.summon_toggle"), btn -> {
				if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
					ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.TOGGLE_SUMMON, 0));
				} else {
					PersonaHudOverlay.toggleDemoSummon();
				}
			})
				.bounds(cardLeft + 12, cardTop + CARD_H - 30, 68, 20)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.switch"), btn -> this.minecraft.setScreen(new PersonaEquipScreen(this)))
				.bounds(cardLeft + 83, cardTop + CARD_H - 30, 48, 20)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.fusion"), btn -> this.minecraft.setScreen(new VelvetFusionScreen(this)))
				.bounds(cardLeft + 134, cardTop + CARD_H - 30, 48, 20)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("screen.personacraft.status.compendium"), btn -> this.minecraft.setScreen(new PersonaCompendiumScreen(this)))
				.bounds(cardLeft + 185, cardTop + CARD_H - 30, 62, 20)
				.build()
		);

		this.addRenderableWidget(
			Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
				.bounds(cardLeft + CARD_W - 49, cardTop + CARD_H - 30, 38, 20)
				.build()
		);
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		guiGraphics.fill(0, 0, this.width, this.height, COLOR_BG_OVERLAY);

		// Main Velvet/Phantom card
		guiGraphics.fill(cardLeft - 2, cardTop - 2, cardLeft + CARD_W + 2, cardTop + CARD_H + 2, COLOR_BORDER);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + CARD_W, cardTop + CARD_H, COLOR_CARD_BG);
		guiGraphics.fill(cardLeft, cardTop, cardLeft + 4, cardTop + CARD_H, COLOR_CRIMSON);

		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		PersonaData persona = snapshot.activePersona();

		// Title bar
		String modeBadge = PersonaHudOverlay.isLiveData() ? "LIVE" : "PREVIEW";
		guiGraphics.drawString(this.font, this.title.getString().toUpperCase(), cardLeft + 14, cardTop + 10, COLOR_TEXT, true);
		guiGraphics.drawString(this.font, modeBadge, cardLeft + CARD_W - this.font.width(modeBadge) - 12, cardTop + 10, COLOR_VELVET, true);
		guiGraphics.fill(cardLeft + 14, cardTop + 23, cardLeft + CARD_W - 14, cardTop + 24, COLOR_BORDER);

		if (persona == null) {
			guiGraphics.drawCenteredString(this.font, Component.translatable("screen.personacraft.status.empty"), this.width / 2, cardTop + 80, COLOR_MUTED);
			super.render(guiGraphics, mouseX, mouseY, partialTick);
			return;
		}

		// Left column: Persona Identity & Stats
		int leftX = cardLeft + 14;
		int colY = cardTop + 34;
		guiGraphics.drawString(this.font, persona.displayName().toUpperCase(), leftX, colY, COLOR_GOLD, true);
		guiGraphics.drawString(this.font, persona.arcana().name() + " ARCANA", leftX, colY + 12, COLOR_MUTED, false);
		guiGraphics.drawString(this.font, "LV. " + persona.level(), leftX, colY + 26, COLOR_TEXT, true);

		// XP Bar
		int xpBarW = 118;
		float xpRatio = persona.nextLevelXp() > 0 ? Math.clamp((float) persona.currentXp() / persona.nextLevelXp(), 0.0f, 1.0f) : 0.0f;
		int xpPct = Math.round(xpRatio * 100.0f);
		guiGraphics.drawString(this.font, "EXP " + persona.currentXp() + "/" + persona.nextLevelXp() + " (" + xpPct + "%)", leftX, colY + 42, COLOR_MUTED, false);
		guiGraphics.fill(leftX, colY + 53, leftX + xpBarW, colY + 58, 0xFF1E293B);
		guiGraphics.fill(leftX, colY + 53, leftX + Math.round(xpBarW * xpRatio), colY + 58, COLOR_GOLD);

		// HP & SP summary
		guiGraphics.drawString(this.font, "HP: " + snapshot.hp() + " / " + snapshot.maxHp(), leftX, colY + 68, COLOR_CRIMSON, false);
		guiGraphics.drawString(this.font, "SP: " + snapshot.sp() + " / " + snapshot.maxSp(), leftX, colY + 80, 0xFF38BDF8, false);

		String stateText = snapshot.summoned() ? "STATE: SUMMONED" : "STATE: STANDBY";
		guiGraphics.drawString(this.font, stateText, leftX, colY + 89, snapshot.summoned() ? COLOR_VELVET : COLOR_MUTED, false);
		String traitText = this.font.plainSubstrByWidth(arcanaTrait(persona.arcana()), 122);
		guiGraphics.drawString(this.font, traitText, leftX, colY + 99, COLOR_GOLD, false);
		PersonaEvolutionRegistry.getAwakenedForm(persona.id()).ifPresent(evo -> {
			boolean ready = persona.level() >= PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL;
			String suffix = ready ? " (READY)" : (" (Lv." + PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL + ")");
			String evoText = this.font.plainSubstrByWidth("Awaken -> " + evo.name().toUpperCase() + suffix, 122);
			guiGraphics.drawString(this.font, evoText, leftX, colY + 109, ready ? 0xFF4ADE80 : COLOR_MUTED, false);
		});

		// Vertical divider
		int rightX = cardLeft + 148;
		guiGraphics.fill(rightX - 8, cardTop + 32, rightX - 7, cardTop + CARD_H - 38, COLOR_BORDER);

		// Right column: Skill Deck
		guiGraphics.drawString(this.font, "SKILL DECK", rightX, colY, COLOR_TEXT, true);
		List<SkillData> skills = persona.skills();
		int skillY = colY + 16;
		SkillData hoveredSkill = null;
		for (int i = 0; i < Math.min(skills.size(), 6); i++) {
			SkillData skill = skills.get(i);
			boolean selected = (i == snapshot.selectedSkillIndex());
			boolean hovered = mouseX >= rightX && mouseX <= cardLeft + CARD_W - 14 && mouseY >= skillY - 2 && mouseY <= skillY + 14;
			if (hovered) {
				hoveredSkill = skill;
			}

			if (selected || hovered) {
				guiGraphics.fill(rightX - 2, skillY - 2, cardLeft + CARD_W - 14, skillY + 14, selected ? 0x55E63946 : 0x333A86FF);
			}

			int elemColor = PersonaHudOverlay.elementColor(skill.element());
			guiGraphics.fill(rightX, skillY + 1, rightX + 4, skillY + 11, elemColor);

			String name = skill.unlocked() ? skill.displayName() : "???";
			int effectiveCost = snapshot.oneMoreTicks() > 0 ? Math.max(0, skill.spCost() / 2) : skill.spCost();
			boolean affordable = snapshot.sp() >= effectiveCost;
			guiGraphics.drawString(this.font, name, rightX + 8, skillY + 2, !affordable ? 0xFF64748B : (selected ? COLOR_TEXT : COLOR_MUTED), false);

			String sp = skill.cooldownTicks() > 0
				? (skill.cooldownTicks() / 20 + 1) + "s"
				: (effectiveCost > 0 ? effectiveCost + " SP" : "FREE");
			int spColor = skill.cooldownTicks() > 0
				? COLOR_CRIMSON
				: (!affordable ? 0xFF64748B : (snapshot.oneMoreTicks() > 0 && skill.spCost() > 0 ? COLOR_GOLD : 0xFF38BDF8));
			guiGraphics.drawString(this.font, sp, cardLeft + CARD_W - 18 - this.font.width(sp), skillY + 2, spColor, false);
			if (skill.cooldownTicks() > 0) {
				float cdRatio = Math.clamp(skill.cooldownTicks() / 100.0f, 0.0f, 1.0f);
				int trackW = (cardLeft + CARD_W - 14) - (rightX - 2);
				int cdW = Math.round(trackW * cdRatio);
				if (cdW > 0) {
					guiGraphics.fill(rightX - 2, skillY + 13, rightX - 2 + cdW, skillY + 14, COLOR_CRIMSON);
				}
			}
			skillY += 18;
		}

		if (hoveredSkill != null) {
			final SkillData targetSkill = hoveredSkill;
			int power = SkillRegistry.get(targetSkill.id()).map(s -> s.basePower()).orElse(0);
			String info = this.font.plainSubstrByWidth(
				targetSkill.element().name() + " • PWR " + power + " • " + targetSkill.spCost() + " SP",
				(cardLeft + CARD_W - 14) - rightX
			);
			guiGraphics.drawString(this.font, info, rightX, cardTop + 140, COLOR_GOLD, false);
		}

		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
			if (snapshot.activePersona() != null) {
				int rightX = cardLeft + 148;
				int skillY = cardTop + 50;
				List<SkillData> skills = snapshot.activePersona().skills();
				for (int i = 0; i < Math.min(skills.size(), 6); i++) {
					if (mouseX >= rightX && mouseX <= cardLeft + CARD_W - 14 && mouseY >= skillY - 2 && mouseY <= skillY + 14) {
						if (i == snapshot.selectedSkillIndex() && snapshot.summoned()) {
							if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
								ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.CAST_SELECTED, 0));
							} else {
								PersonaCutInOverlay.trigger(snapshot.activePersona(), skills.get(i));
							}
							this.onClose();
							return true;
						}
						if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
							ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.SELECT_SKILL, i));
						} else {
							PersonaHudOverlay.selectSkill(i);
						}
						if (this.minecraft != null && this.minecraft.player != null) {
							this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.25f);
						}
						return true;
					}
					skillY += 18;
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

	private static String arcanaTrait(com.garlou.personacraft.persona.Arcana arcana) {
		return switch (arcana) {
			case FOOL -> "Trait: +20% XP & 1MORE Spd";
			case MAGICIAN -> "Trait: SP Regen x2";
			case LOVERS -> "Trait: HP Regen";
			case CHARIOT, STRENGTH, TOWER -> "Trait: Strength I";
			case PRIESTESS -> "Trait: +25% Heal & Absorb";
			case EMPRESS -> "Trait: +15% Skill Dmg";
			case DEATH -> "Trait: +15% Dmg & NightVis";
			default -> "Trait: Velvet Resonance";
		};
	}
}
