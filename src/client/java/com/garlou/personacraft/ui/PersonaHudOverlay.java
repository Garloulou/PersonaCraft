package com.garlou.personacraft.ui;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.persona.Arcana;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.Persona;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Lane A (PC1 - UI & Client) Persona-styled HUD overlay.
 */
public final class PersonaHudOverlay {
	private static final int PANEL_WIDTH = 164;
	private static final int MARGIN_X = 10;
	private static final int MARGIN_Y = 10;

	private static final int COLOR_BG = 0xCC0D0E14;
	private static final int COLOR_BORDER_DARK = 0xFF1B1F30;
	private static final int COLOR_ACCENT_CRIMSON = 0xFFE63946;
	private static final int COLOR_ACCENT_VELVET = 0xFF3A86FF;
	private static final int COLOR_HP_FILL = 0xFFE63946;
	private static final int COLOR_SP_FILL = 0xFF38BDF8;
	private static final int COLOR_BAR_TRACK = 0xFF232634;
	private static final int COLOR_TEXT_MAIN = 0xFFF8FAFC;
	private static final int COLOR_TEXT_MUTED = 0xFF94A3B8;
	private static final int COLOR_GOLD = 0xFFFACC15;

	private static HudSnapshot liveSnapshot = HudSnapshot.empty();
	private static boolean hudVisible = true;
	private static boolean hudLeft = false;
	private static boolean demoSummoned = false;
	private static int demoSkillIndex = 0;

	private static PersonaData demoPersona = new PersonaData(
		"arsene",
		"Arsene",
		Arcana.FOOL,
		1,
		25,
		100,
		List.of(
			new SkillData("eiha", "Eiha", Element.CURSE, 4, 0, true),
			new SkillData("cleave", "Cleave", Element.PHYSICAL, 0, 0, true),
			new SkillData("agi", "Agi", Element.FIRE, 4, 0, true),
			new SkillData("dia", "Dia", Element.SUPPORT, 3, 20, true)
		)
	);

	private PersonaHudOverlay() {
	}

	public static void update(HudSnapshot snapshot) {
		liveSnapshot = snapshot != null ? snapshot : HudSnapshot.empty();
	}

	public static HudSnapshot getSnapshot() {
		if (liveSnapshot.activePersona() != null) {
			return liveSnapshot;
		}
		return new HudSnapshot(demoPersona, 92, 100, 38, 45, demoSkillIndex, demoSummoned, demoSummoned ? 40 : 0);
	}

	public static void setDemoPersona(Persona persona) {
		if (persona == null) {
			return;
		}
		List<SkillData> skillData = persona.skills().stream()
			.map(s -> new SkillData(s.id(), s.name(), s.element(), s.spCost(), 0, true))
			.toList();
		demoPersona = new PersonaData(
			persona.id(),
			persona.name(),
			persona.arcana(),
			persona.level(),
			0,
			persona.level() * 100,
			skillData
		);
		demoSkillIndex = 0;
	}

	public static void toggleHud() {
		hudVisible = !hudVisible;
	}

	public static void toggleHudCorner() {
		hudLeft = !hudLeft;
		hudVisible = true;
	}

	public static void cycleSkill() {
		HudSnapshot snapshot = getSnapshot();
		if (snapshot.activePersona() == null || snapshot.activePersona().skills().isEmpty()) {
			return;
		}
		demoSkillIndex = (demoSkillIndex + 1) % snapshot.activePersona().skills().size();
	}

	public static void selectSkill(int index) {
		HudSnapshot snapshot = getSnapshot();
		if (snapshot.activePersona() == null || snapshot.activePersona().skills().isEmpty()) {
			return;
		}
		if (index >= 0 && index < snapshot.activePersona().skills().size()) {
			demoSkillIndex = index;
		}
	}

	public static boolean isLiveData() {
		return liveSnapshot.activePersona() != null;
	}

	public static void toggleDemoSummon() {
		demoSummoned = !demoSummoned;
	}

	public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (!hudVisible || mc.options.hideGui || mc.player == null) {
			return;
		}

		HudSnapshot snapshot = getSnapshot();
		PersonaData persona = snapshot.activePersona();
		if (persona == null) {
			return;
		}

		Font font = mc.font;
		int screenWidth = guiGraphics.guiWidth();
		int x = hudLeft ? MARGIN_X : (screenWidth - PANEL_WIDTH - MARGIN_X);
		int y = MARGIN_Y;

		List<SkillData> skills = persona.skills();
		int skillRows = Math.min(skills.size(), 4);
		int rawIndex = liveSnapshot.activePersona() != null ? snapshot.selectedSkillIndex() : demoSkillIndex;
		int activeIndex = skills.isEmpty() ? 0 : Math.clamp(rawIndex, 0, skills.size() - 1);
		int panelHeight = 62 + (skillRows * 14);

		// Angled Phantom/Velvet backdrop
		guiGraphics.fill(x - 3, y - 2, x + PANEL_WIDTH + 2, y + panelHeight + 2, COLOR_BORDER_DARK);
		guiGraphics.fill(x, y, x + PANEL_WIDTH, y + panelHeight, COLOR_BG);
		guiGraphics.fill(x, y, x + 3, y + panelHeight, snapshot.summoned() ? COLOR_ACCENT_VELVET : COLOR_ACCENT_CRIMSON);

		// Header: Persona Name + Level + Arcana
		String lvText = "LV." + persona.level();
		int lvWidth = font.width(lvText);
		String rawHeader = persona.displayName().toUpperCase();
		int maxHeaderW = PANEL_WIDTH - lvWidth - 18;
		String header = font.plainSubstrByWidth(rawHeader, maxHeaderW);
		if (header.length() < rawHeader.length() && header.length() > 1) {
			header = header.substring(0, header.length() - 1) + "…";
		}
		guiGraphics.drawString(font, header, x + 8, y + 6, COLOR_TEXT_MAIN, true);
		guiGraphics.drawString(font, lvText, x + PANEL_WIDTH - lvWidth - 6, y + 6, COLOR_GOLD, true);

		String arcanaText = persona.arcana().name() + (snapshot.summoned() ? " • SUMMONED" : "");
		int arcanaColor = snapshot.summoned() ? COLOR_ACCENT_VELVET : COLOR_TEXT_MUTED;
		guiGraphics.drawString(font, arcanaText, x + 8, y + 17, arcanaColor, false);

		if (skills.size() > 4) {
			String deckPos = (activeIndex + 1) + "/" + skills.size();
			guiGraphics.drawString(font, deckPos, x + PANEL_WIDTH - font.width(deckPos) - 6, y + 17, COLOR_TEXT_MUTED, false);
		}

		// HP & SP Bars
		drawStatBar(guiGraphics, font, x + 8, y + 30, PANEL_WIDTH - 16, "HP", snapshot.hp(), snapshot.maxHp(), COLOR_HP_FILL);
		drawStatBar(guiGraphics, font, x + 8, y + 43, PANEL_WIDTH - 16, "SP", snapshot.sp(), snapshot.maxSp(), COLOR_SP_FILL);

		// Skill List (sliding window of up to 4 skills so index >= 4 stays visible)
		int skillY = y + 58;
		int startIdx = skills.size() > 4 ? Math.clamp(activeIndex - 3, 0, skills.size() - 4) : 0;
		for (int row = 0; row < skillRows; row++) {
			int i = startIdx + row;
			SkillData skill = skills.get(i);
			boolean selected = (i == activeIndex);
			if (selected) {
				guiGraphics.fill(x + 6, skillY - 1, x + PANEL_WIDTH - 6, skillY + 11, 0x55E63946);
				guiGraphics.fill(x + 6, skillY - 1, x + 8, skillY + 11, COLOR_ACCENT_CRIMSON);
				guiGraphics.drawString(font, ">", x + 1, skillY + 1, COLOR_GOLD, true);
			}

			int elemColor = elementColor(skill.element());
			guiGraphics.fill(x + 11, skillY + 1, x + 15, skillY + 9, elemColor);

			int effectiveCost = snapshot.oneMoreTicks() > 0 ? Math.max(0, skill.spCost() / 2) : skill.spCost();
			boolean affordable = snapshot.sp() >= effectiveCost;
			String skillName = skill.unlocked() ? skill.displayName() : "???";
			int nameColor = !affordable ? 0xFF64748B : (selected ? COLOR_TEXT_MAIN : COLOR_TEXT_MUTED);
			guiGraphics.drawString(font, skillName, x + 19, skillY + 1, nameColor, false);

			String costText = skill.cooldownTicks() > 0
				? (skill.cooldownTicks() / 20 + 1) + "s"
				: (effectiveCost > 0 ? effectiveCost + " SP" : "FREE");
			int costColor = skill.cooldownTicks() > 0
				? COLOR_ACCENT_CRIMSON
				: (!affordable ? 0xFF64748B : (snapshot.oneMoreTicks() > 0 && skill.spCost() > 0 ? COLOR_GOLD : COLOR_SP_FILL));
			guiGraphics.drawString(font, costText, x + PANEL_WIDTH - font.width(costText) - 8, skillY + 1, costColor, false);

			if (skill.cooldownTicks() > 0) {
				float cdRatio = Math.clamp(skill.cooldownTicks() / 100.0f, 0.0f, 1.0f);
				int cdW = Math.round((PANEL_WIDTH - 14) * cdRatio);
				if (cdW > 0) {
					guiGraphics.fill(x + 7, skillY + 10, x + 7 + cdW, skillY + 11, COLOR_ACCENT_CRIMSON);
				}
			}

			skillY += 14;
		}

		// 1 MORE! Banner
		if (snapshot.oneMoreTicks() > 0) {
			int bannerY = y + panelHeight + 4;
			int bannerX = hudLeft ? x : (x + PANEL_WIDTH - 62);
			boolean pulse = ((System.currentTimeMillis() / 220L) % 2L) == 0L;
			int bannerBg = pulse ? COLOR_ACCENT_CRIMSON : 0xFFB91C1C;
			guiGraphics.fill(bannerX, bannerY, bannerX + 62, bannerY + 13, bannerBg);
			guiGraphics.drawString(font, "1 MORE!", bannerX + 8, bannerY + 3, COLOR_GOLD, true);

			int spHalfX = hudLeft ? (bannerX + 66) : x;
			guiGraphics.drawString(font, "-50% SP", spHalfX, bannerY + 3, COLOR_GOLD, true);

			float oneMoreRatio = Math.clamp(snapshot.oneMoreTicks() / 100.0f, 0.0f, 1.0f);
			guiGraphics.fill(bannerX, bannerY + 12, bannerX + 62, bannerY + 14, 0xFF1E293B);
			guiGraphics.fill(bannerX, bannerY + 12, bannerX + Math.round(62 * oneMoreRatio), bannerY + 14, COLOR_GOLD);

			guiGraphics.fill(bannerX, bannerY + 15, bannerX + 62, bannerY + 26, 0xDD0D0E14);
			guiGraphics.drawString(font, "[X] ALL-OUT", bannerX + 4, bannerY + 17, COLOR_TEXT_MAIN, false);

			guiGraphics.fill(bannerX, bannerY + 27, bannerX + 62, bannerY + 38, 0xDD0D0E14);
			guiGraphics.drawString(font, "[B] BATON", bannerX + 4, bannerY + 29, COLOR_ACCENT_VELVET, false);
		} else {
			String hint = snapshot.summoned()
				? "[C] Cast [R] Skill [P] Menu"
				: "[G] Summon [P] Menu";
			int hintX = hudLeft ? x : (x + PANEL_WIDTH - font.width(hint));
			guiGraphics.drawString(font, hint, hintX, y + panelHeight + 4, 0x9994A3B8, false);
		}

		// Sleek EXP progress bar along bottom edge
		float xpRatio = persona.nextLevelXp() > 0 ? Math.clamp((float) persona.currentXp() / persona.nextLevelXp(), 0.0f, 1.0f) : 0.0f;
		guiGraphics.fill(x, y + panelHeight - 2, x + PANEL_WIDTH, y + panelHeight, COLOR_BAR_TRACK);
		if (xpRatio > 0.0f) {
			guiGraphics.fill(x, y + panelHeight - 2, x + Math.round(PANEL_WIDTH * xpRatio), y + panelHeight, COLOR_GOLD);
		}
	}

	private static void drawStatBar(GuiGraphics guiGraphics, Font font, int x, int y, int width, String label, int value, int max, int fillColor) {
		guiGraphics.drawString(font, label, x, y + 1, COLOR_TEXT_MAIN, false);
		int barX = x + 18;
		int barWidth = width - 54;
		float ratio = max > 0 ? Math.clamp((float) value / max, 0.0f, 1.0f) : 0.0f;
		boolean low = max > 0 && ratio <= 0.25f;
		boolean pulse = low && ((System.currentTimeMillis() / 300L) % 2L) == 0L;
		guiGraphics.fill(barX, y + 2, barX + barWidth, y + 8, pulse ? 0xFF4C1D24 : COLOR_BAR_TRACK);

		int filled = Math.round(barWidth * ratio);
		if (filled > 0) {
			guiGraphics.fill(barX, y + 2, barX + filled, y + 8, pulse ? COLOR_GOLD : fillColor);
		}

		String valText = value + "/" + max;
		guiGraphics.drawString(font, valText, x + width - font.width(valText), y + 1, low ? COLOR_GOLD : COLOR_TEXT_MAIN, false);
	}

	public static int elementColor(Element element) {
		return switch (element) {
			case FIRE -> 0xFFF97316;
			case ICE -> 0xFF38BDF8;
			case ELECTRIC -> 0xFFFACC15;
			case WIND -> 0xFF4ADE80;
			case PSYCHIC -> 0xFFF472B6;
			case NUCLEAR -> 0xFF22D3EE;
			case BLESS -> 0xFFFEF08A;
			case CURSE -> 0xFFA855F7;
			case ALMIGHTY -> 0xFFFFFFFF;
			case SUPPORT -> 0xFF34D399;
			case PHYSICAL, GUN -> 0xFFEF4444;
		};
	}
}
