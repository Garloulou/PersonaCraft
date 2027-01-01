package com.garlou.personacraft.client.ui;

import com.garlou.personacraft.client.ClientState;
import com.garlou.personacraft.client.Keys;
import com.garlou.personacraft.combat.Affinities;
import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.entity.ShadowMob;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.Affinity;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Skill;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.Deque;

/** HUD en jeu. Haut gauche : double, Focus, skill. Viseur : affinité de la cible. Haut : annonces. Invisible avant l'éveil. */
public final class Hud {
	private static final long CALLOUT_MS = 2200;
	private static final Deque<Net.Callout> QUEUE = new ArrayDeque<>();
	private static Net.Callout current;
	private static long since;
	private static LivingEntity target;
	private static float shownFocus;

	private Hud() {
	}

	public static void push(Net.Callout callout) {
		if (callout.big()) {
			QUEUE.clear();
			current = null;
			QUEUE.addFirst(callout);
		} else {
			QUEUE.addLast(callout);
		}
	}

	public static void clear() {
		QUEUE.clear();
		current = null;
		target = null;
	}

	/** Une recherche de cible par tick suffit, pas une par image. */
	public static void tick(Minecraft mc) {
		Skill skill = ClientState.selected();
		target = mc.player == null || skill == null || skill.element() == Element.SUPPORT ? null : CombatEngine.findTarget(mc.player);
		shownFocus = Mth.lerp(0.35f, shownFocus, ClientState.get().focus());
	}

	public static void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null) {
			return;
		}
		if (ClientState.awakened() && !mc.player.isSpectator() && !mc.getDebugOverlay().showDebugScreen()) {
			panel(g, mc.font);
			if (mc.screen == null) {
				reticle(g, mc);
				prompts(g, mc);
			}
		}
		callouts(g);
	}

	private static void panel(GuiGraphics g, Font font) {
		Net.Sync s = ClientState.get();
		Persona persona = ClientState.persona();
		boolean encore = ClientState.encore() > 0;
		int x = 8;
		int y = 14;
		Draw.plaque(g, x, y, 128, 38, Draw.PLUM, encore ? Draw.TEAL : Draw.BRASS_DARK);
		// Médaillon 3D
		Draw.plaque(g, x + 3, y - 8, 32, 43, Draw.PLUM_LIGHT, Draw.BRASS);
		g.flush();
		g.enableScissor(x + 3, y - 8, x + 35, y + 35);
		Draw.actor(g, persona.id(), x + 19, y + (persona.id().equals("vesper") ? 50 : 32), persona.id().equals("vesper") ? 27 : 20, 25, 0, false);
		g.disableScissor();
		g.pose().pushPose();
		g.pose().translate(0, 0, 300);
		String level = String.valueOf(ClientState.level(persona.id()));
		g.drawString(font, level, x + 33 - font.width(level), y + 26, Draw.BRASS, true);

		int tx = x + 40;
		g.drawString(font, persona.label(), tx, y + 4, Draw.IVORY, false);
		String focus = String.valueOf(s.focus());
		g.drawString(font, focus, x + 124 - font.width(focus), y + 4, Draw.TEAL, false);
		Draw.bar(g, tx, y + 15, 84, 4, s.maxFocus() == 0 ? 0 : shownFocus / s.maxFocus(), 0xFF3FC1B0);

		Skill skill = ClientState.selected();
		if (skill != null) {
			int cooldown = ClientState.cooldown(skill);
			int cost = CombatEngine.cost(skill, encore);
			boolean usable = cooldown == 0 && s.focus() >= cost;
			Draw.gem(g, tx + 4, y + 28, 4, skill.element());
			g.drawString(font, skill.label(), tx + 12, y + 24, usable ? Draw.IVORY : Draw.MUTED, false);
			String costText = String.valueOf(cost);
			g.drawString(font, costText, x + 124 - font.width(costText), y + 24, encore ? Draw.TEAL : s.focus() >= cost ? Draw.BRASS : 0xFFE0685A, false);
			if (cooldown > 0) {
				Draw.bar(g, tx, y + 34, 84, 2, 1 - (float) cooldown / skill.cooldown(), Draw.BRASS);
			}
		}
		g.pose().popPose();
	}

	private static void reticle(GuiGraphics g, Minecraft mc) {
		if (target == null || !target.isAlive()) {
			return;
		}
		Skill skill = ClientState.selected();
		if (skill == null) {
			return;
		}
		Affinity affinity = Affinities.of(target, skill.element());
		int color = switch (affinity) {
			case WEAK -> Draw.BRASS;
			case NORMAL -> Draw.IVORY;
			case RESIST, BLOCK -> Draw.MUTED;
		};
		float cx = g.guiWidth() / 2f;
		float cy = g.guiHeight() / 2f;
		float r = affinity == Affinity.WEAK ? 10 + Mth.sin(System.currentTimeMillis() / 90f) : 10;
		for (int sx = -1; sx <= 1; sx += 2) {
			// chevrons de part et d'autre du viseur
			float a = cx + sx * r;
			float b = cx + sx * (r + 3);
			if (sx < 0) {
				Draw.quad(g, a, cy - 4, b, cy, b + 1.5f, cy, a + 1.5f, cy - 4, color);
				Draw.quad(g, b, cy, a, cy + 4, a + 1.5f, cy + 4, b + 1.5f, cy, color);
			} else {
				Draw.quad(g, a - 1.5f, cy - 4, b - 1.5f, cy, b, cy, a, cy - 4, color);
				Draw.quad(g, b - 1.5f, cy, a - 1.5f, cy + 4, a, cy + 4, b, cy, color);
			}
		}
		if (affinity != Affinity.NORMAL && !(target instanceof ShadowMob shadow && shadow.isStaggeredPose())) {
			Draw.centered(g, Component.translatable("affinity.personacraft." + affinity.name().toLowerCase()), cx, cy + 12, color, 0.75f);
		}
		// Nom et vie de la cible
		Draw.centered(g, target.getDisplayName(), cx, 24, Draw.IVORY, 1);
		Draw.bar(g, cx - 40, 35, 80, 3, target.getHealth() / target.getMaxHealth(), 0xFFC8503C);
	}

	private static void prompts(GuiGraphics g, Minecraft mc) {
		float cx = g.guiWidth() / 2f;
		float y = g.guiHeight() - 78;
		if (ClientState.get().finale()) {
			float pulse = 1.15f + Mth.sin(System.currentTimeMillis() / 120f) * 0.06f;
			Component text = Component.translatable("hud.personacraft.finale", Keys.FINALE.getTranslatedKeyMessage());
			float w = mc.font.width(text) * 1.15f + 20;
			Draw.plaque(g, cx - w / 2, y - 5, w, 18, Draw.PLUM, Draw.BRASS);
			Draw.centered(g, text, cx, y, Draw.BRASS, pulse);
		} else if (ClientState.encore() > 0) {
			Component text = Component.translatable("hud.personacraft.encore", Keys.CAST.getTranslatedKeyMessage());
			Draw.centered(g, text, cx, y, Draw.TEAL, 1);
			Draw.bar(g, cx - 40, y + 11, 80, 2, ClientState.encore() / 100f, Draw.TEAL);
		}
	}

	private static void callouts(GuiGraphics g) {
		long now = System.currentTimeMillis();
		if (current == null || now - since > CALLOUT_MS) {
			current = QUEUE.pollFirst();
			since = now;
		}
		if (current == null) {
			return;
		}
		float t = (now - since) / (float) CALLOUT_MS;
		float open = Mth.clamp(Math.min(t / 0.1f, (1 - t) / 0.12f), 0, 1);
		open = 1 - (1 - open) * (1 - open);
		float cx = g.guiWidth() / 2f;
		g.pose().pushPose();
		g.pose().translate(0, 0, 400);
		if (current.big()) {
			grand(g, cx, open, t);
		} else {
			Font font = Minecraft.getInstance().font;
			float w = Math.max(font.width(current.title()) * 1.2f, font.width(current.detail())) + 28;
			Draw.plaque(g, cx - w / 2 * open, 46, w * open, 28, Draw.PLUM, current.color());
			if (open > 0.8f) {
				Draw.centered(g, current.title(), cx, 50, current.color(), 1.2f);
				Draw.centered(g, current.detail(), cx, 63, Draw.IVORY, 1);
			}
		}
		g.pose().popPose();
	}

	/** Lever de rideau : deux pans s'écartent derrière le double en action. */
	private static void grand(GuiGraphics g, float cx, float open, float t) {
		float w = g.guiWidth();
		float cy = g.guiHeight() * 0.42f;
		float h = 38 * open;
		Draw.quad(g, 0, cy - h - 2, 0, cy + h + 2, w, cy + h + 2, w, cy - h - 2, current.color());
		Draw.quad(g, 0, cy - h, 0, cy + h, w, cy + h, w, cy - h, 0xFF1B1430);
		int folds = 7;
		for (int i = 0; i < folds; i++) {
			float fw = w * 0.16f / folds;
			int shade = i % 2 == 0 ? 0xFF4A2C5E : 0xFF3A2150;
			float left = i * fw;
			Draw.quad(g, left, cy - h, left, cy + h, left + fw, cy + h, left + fw, cy - h, shade);
			Draw.quad(g, w - left - fw, cy - h, w - left - fw, cy + h, w - left, cy + h, w - left, cy - h, shade);
		}
		if (open > 0.7f && ClientState.awakened()) {
			g.flush();
			g.enableScissor(0, (int) (cy - h), (int) w, (int) (cy + h));
			Draw.actor(g, ClientState.persona().id(), w * 0.26f, cy + 62, 46, 20, Math.min(0.99f, t * 2f), false);
			g.disableScissor();
			g.pose().translate(0, 0, 320);
			Draw.centered(g, current.title(), cx + w * 0.08f, cy - 16, current.color(), 2.4f);
			Draw.centered(g, current.detail(), cx + w * 0.08f, cy + 10, Draw.IVORY, 1.2f);
		}
	}
}
