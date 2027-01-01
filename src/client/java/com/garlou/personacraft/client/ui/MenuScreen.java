package com.garlou.personacraft.client.ui;

import com.garlou.personacraft.client.ClientState;
import com.garlou.personacraft.client.Keys;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.Affinity;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Personas;
import com.garlou.personacraft.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Menu unique à trois onglets : Masques (collection et équipement), Loge (fusion), Guide (règles et touches). */
public class MenuScreen extends Screen {
	public enum Tab { MASKS, LODGE, GUIDE }

	private record Zone(float x, float y, float w, float h, Runnable action) {
		boolean has(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private static final int W = 340;
	private static final int H = 200;
	private final List<Zone> zones = new ArrayList<>();
	private Tab tab;
	private String shown;
	private int left;
	private int top;

	public MenuScreen(Tab tab) {
		super(Component.translatable("screen.personacraft.menu"));
		this.tab = ClientState.awakened() ? tab : Tab.GUIDE;
		this.shown = ClientState.awakened() ? ClientState.get().active() : Personas.STARTER;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2 + 8;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		zones.clear();
		Draw.plaque(g, left, top, W, H, Draw.PLUM, Draw.BRASS);
		for (int i = 0; i < Tab.values().length; i++) {
			Tab t = Tab.values()[i];
			float x = left + 12 + i * 84;
			boolean on = t == tab;
			Draw.plaque(g, x, top - 18, 80, on ? 20 : 16, on ? Draw.PLUM_LIGHT : Draw.PLUM, on ? Draw.BRASS : Draw.BRASS_DARK);
			Draw.centered(g, Component.translatable("screen.personacraft.tab." + t.name().toLowerCase()), x + 40, top - 13, on ? Draw.BRASS : Draw.MUTED, 1);
			zones.add(new Zone(x, top - 18, 80, 18, () -> tab = t));
		}
		switch (tab) {
			case MASKS -> masks(g, mouseX, mouseY);
			case LODGE -> lodge(g, mouseX, mouseY);
			case GUIDE -> guide(g);
		}
	}

	// ------------------------------------------------------------------ Masques

	private void masks(GuiGraphics g, int mx, int my) {
		int y = top + 12;
		for (Persona p : Personas.all()) {
			boolean owned = ClientState.level(p.id()) > 0;
			boolean active = p.id().equals(ClientState.get().active());
			Draw.plaque(g, left + 10, y, 96, 24, p.id().equals(shown) ? 0xFF4A3670 : Draw.PLUM_LIGHT, active ? Draw.TEAL : Draw.BRASS_DARK);
			if (owned) {
				g.renderItem(new ItemStack(ModItems.mask(p.id())), left + 14, y + 4);
				g.drawString(font, p.label(), left + 34, y + 4, Draw.IVORY, false);
				g.drawString(font, Component.translatable("screen.personacraft.level", ClientState.level(p.id())), left + 34, y + 14, active ? Draw.TEAL : Draw.BRASS, false);
			} else {
				g.drawString(font, "?", left + 20, y + 8, Draw.MUTED, false);
				g.drawString(font, "???", left + 34, y + 8, Draw.MUTED, false);
			}
			zones.add(new Zone(left + 10, y, 96, 24, () -> shown = p.id()));
			y += 29;
		}

		Persona p = Personas.get(shown);
		int level = ClientState.level(shown);
		boolean owned = level > 0;
		Draw.plaque(g, left + 114, top + 12, 92, 176, 0xFF241A3C, Draw.BRASS_DARK);
		boolean tall = shown.equals("vesper");
		Draw.actor(g, shown, left + 160, top + 150, tall ? 40 : 52, 180 + (System.currentTimeMillis() % 9000) / 25f, 0, !owned);
		g.pose().pushPose();
		g.pose().translate(0, 0, 320);
		Draw.centered(g, owned ? p.label() : Component.literal("???"), left + 160, top + 18, Draw.BRASS, 1.1f);
		if (owned && !shown.equals(ClientState.get().active())) {
			button(g, left + 124, top + 166, 72, Component.translatable("screen.personacraft.equip"), true, mx, my,
				() -> ClientState.send(Net.Action.Kind.EQUIP, shown));
		} else if (owned) {
			Draw.centered(g, Component.translatable("screen.personacraft.equipped"), left + 160, top + 172, Draw.TEAL, 1);
		}

		int x = left + 214;
		if (!owned) {
			g.drawWordWrap(font, Component.translatable("hint.personacraft." + shown), x, top + 16, 116, Draw.IVORY);
			g.pose().popPose();
			return;
		}
		int[] progress = ClientState.get().owned().get(shown);
		g.drawString(font, Component.translatable("screen.personacraft.xp", progress[1], progress[2]), x, top + 14, Draw.MUTED, false);
		Draw.bar(g, x, top + 25, 116, 3, (float) progress[1] / progress[2], Draw.BRASS);
		int sy = top + 36;
		for (Persona.Learned learned : p.skills()) {
			boolean known = learned.level() <= level;
			Draw.gem(g, x + 5, sy + 4, 4, learned.skill().element());
			g.drawString(font, learned.skill().label(), x + 14, sy, known ? Draw.IVORY : Draw.MUTED, false);
			Component right = known ? Component.literal(String.valueOf(learned.skill().cost())) : Component.translatable("screen.personacraft.locked", learned.level());
			g.drawString(font, right, x + 116 - font.width(right), sy, known ? Draw.TEAL : Draw.MUTED, false);
			sy += 14;
		}
		sy += 6;
		for (Affinity affinity : new Affinity[]{Affinity.WEAK, Affinity.RESIST, Affinity.BLOCK}) {
			int gx = x + 68;
			boolean any = false;
			for (Element element : Element.values()) {
				if (p.affinity(element) == affinity) {
					if (!any) {
						g.drawString(font, Component.translatable("affinity.personacraft." + affinity.name().toLowerCase()), x, sy, affinity == Affinity.WEAK ? 0xFFE0685A : Draw.MUTED, false);
						any = true;
					}
					Draw.gem(g, gx, sy + 4, 4, element);
					if (mx >= gx - 5 && mx < gx + 5 && my >= sy - 1 && my < sy + 9) {
						g.renderTooltip(font, element.label(), mx, my);
					}
					gx += 14;
				}
			}
			sy += any ? 13 : 0;
		}
		g.pose().popPose();
	}

	// ------------------------------------------------------------------ Loge

	private void lodge(GuiGraphics g, int mx, int my) {
		boolean key = minecraft.player.getInventory().contains(new ItemStack(ModItems.LOGE_KEY));
		for (Personas.Fusion f : Personas.FUSIONS) {
			boolean owned = ClientState.level(f.result()) > 0;
			slot(g, f.first(), left + 16, f.minLevel(), ClientState.level(f.first()) >= f.minLevel());
			Draw.centered(g, Component.literal("+"), left + 111, top + 64, Draw.BRASS, 2);
			slot(g, f.second(), left + 126, f.minLevel(), ClientState.level(f.second()) >= f.minLevel());
			Draw.centered(g, Component.literal("="), left + 224, top + 64, Draw.BRASS, 2);
			slot(g, f.result(), left + 240, 0, owned);

			g.pose().pushPose();
			g.pose().translate(0, 0, 320);
			boolean levels = ClientState.level(f.first()) >= f.minLevel() && ClientState.level(f.second()) >= f.minLevel();
			boolean xp = minecraft.player.experienceLevel >= f.xpLevels() || minecraft.player.hasInfiniteMaterials();
			condition(g, top + 134, Component.translatable("screen.personacraft.need_levels", f.minLevel()), levels);
			condition(g, top + 146, Component.translatable("screen.personacraft.need_xp", f.xpLevels()), xp);
			condition(g, top + 158, Component.translatable("screen.personacraft.need_key"), key);
			if (owned) {
				Draw.centered(g, Component.translatable("screen.personacraft.fused"), left + 280, top + 150, Draw.TEAL, 1);
			} else {
				button(g, left + 234, top + 144, 92, Component.translatable("screen.personacraft.fuse"), levels && xp && key, mx, my,
					() -> ClientState.send(Net.Action.Kind.FUSE, f.result()));
			}
			g.pose().popPose();
		}
	}

	private void slot(GuiGraphics g, String id, int x, int minLevel, boolean ok) {
		boolean owned = ClientState.level(id) > 0;
		Draw.plaque(g, x, top + 20, 82, 104, 0xFF241A3C, ok ? Draw.TEAL : Draw.BRASS_DARK);
		Draw.actor(g, id, x + 41, top + 106, 42, 25, 0, !owned);
		g.pose().pushPose();
		g.pose().translate(0, 0, 320);
		Draw.centered(g, owned ? Personas.get(id).label() : Component.literal("???"), x + 41, top + 25, Draw.IVORY, 1);
		if (minLevel > 0) {
			Draw.centered(g, Component.literal(ClientState.level(id) + " / " + minLevel), x + 41, top + 112, ok ? Draw.TEAL : Draw.MUTED, 1);
		}
		g.pose().popPose();
	}

	private void condition(GuiGraphics g, int y, Component text, boolean ok) {
		g.drawString(font, ok ? "✔" : "✘", left + 18, y, ok ? Draw.TEAL : 0xFFE0685A, false);
		g.drawString(font, text, left + 32, y, ok ? Draw.IVORY : Draw.MUTED, false);
	}

	// ------------------------------------------------------------------ Guide

	private void guide(GuiGraphics g) {
		int y = top + 12;
		for (int i = 1; i <= 5; i++) {
			g.drawString(font, String.valueOf(i), left + 14, y, Draw.BRASS, true);
			Component text = Component.translatable("guide.personacraft." + i);
			g.drawWordWrap(font, text, left + 28, y, W - 42, Draw.IVORY);
			y += font.wordWrapHeight(text, W - 42) + 5;
		}
		y = top + H - 50;
		Draw.quad(g, left + 12, y - 6, left + 12, y - 5, left + W - 12, y - 5, left + W - 12, y - 6, Draw.BRASS_DARK);
		var keys = Keys.ALL;
		for (int i = 0; i < keys.size(); i++) {
			int x = left + 14 + (i % 2) * 162;
			int ky = y + (i / 2) * 15;
			Component name = keys.get(i).getTranslatedKeyMessage();
			int w = font.width(name) + 8;
			Draw.plaque(g, x, ky, w, 11, Draw.PLUM_LIGHT, Draw.BRASS_DARK);
			g.drawString(font, name, x + 4, ky + 2, Draw.BRASS, false);
			g.drawString(font, Component.translatable(keys.get(i).getName()), x + w + 5, ky + 2, Draw.IVORY, false);
		}
	}

	// ------------------------------------------------------------------ Commun

	private void button(GuiGraphics g, int x, int y, int w, Component text, boolean enabled, int mx, int my, Runnable action) {
		Zone zone = new Zone(x, y, w, 18, action);
		boolean hot = enabled && zone.has(mx, my);
		Draw.plaque(g, x, y, w, 18, hot ? Draw.BRASS_DARK : Draw.PLUM_LIGHT, enabled ? Draw.BRASS : 0xFF4A4060);
		Draw.centered(g, text, x + w / 2f, y + 5, enabled ? Draw.IVORY : Draw.MUTED, 1);
		if (enabled) {
			zones.add(zone);
		}
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		for (Zone zone : List.copyOf(zones)) {
			if (zone.has(x, y)) {
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f));
				zone.action.run();
				return true;
			}
		}
		return super.mouseClicked(x, y, button);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (Keys.MENU.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
			onClose();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
