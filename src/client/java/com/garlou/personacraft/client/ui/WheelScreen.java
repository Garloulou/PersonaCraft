package com.garlou.personacraft.client.ui;

import com.garlou.personacraft.client.ClientState;
import com.garlou.personacraft.client.Keys;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Skill;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Roue maintenue : souris = skill, molette = changer de double, relâcher = valider. */
public class WheelScreen extends Screen {
	private static final int RADIUS = 62;
	private int hovered = -1;

	public WheelScreen() {
		super(Component.translatable("screen.personacraft.wheel"));
	}

	@Override
	public void tick() {
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(Keys.WHEEL);
		if (key.getType() == InputConstants.Type.KEYSYM && !InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue())) {
			confirm();
		}
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		confirm();
		return true;
	}

	private void confirm() {
		if (hovered >= 0 && ClientState.knows(hovered)) {
			ClientState.send(Net.Action.Kind.SELECT, String.valueOf(hovered));
		}
		onClose();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		List<String> owned = new ArrayList<>(ClientState.get().owned().keySet());
		if (owned.size() > 1 && dy != 0) {
			int index = owned.indexOf(ClientState.get().active());
			ClientState.send(Net.Action.Kind.EQUIP, owned.get(Math.floorMod(index - (int) Math.signum(dy), owned.size())));
		}
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
		g.fillGradient(0, 0, width, height, 0x30100A20, 0x90100A20);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		Persona persona = ClientState.persona();
		if (persona == null) {
			onClose();
			return;
		}
		float cx = width / 2f;
		float cy = height / 2f;
		int count = persona.skills().size();
		double dx = mouseX - cx;
		double dy = mouseY - cy;
		hovered = dx * dx + dy * dy < 15 * 15 ? -1
			: Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI * 2) * count), count);

		Draw.plaque(g, cx - 24, cy - 28, 48, 56, Draw.PLUM, Draw.BRASS);
		boolean tall = persona.id().equals("vesper");
		Draw.actor(g, persona.id(), cx, cy + 24, tall ? 17 : 24, 25, 0, false);
		g.pose().pushPose();
		g.pose().translate(0, 0, 300);
		Draw.centered(g, persona.label(), cx, cy + 32, Draw.BRASS, 1);
		for (int i = 0; i < count; i++) {
			Persona.Learned learned = persona.skills().get(i);
			Skill skill = learned.skill();
			boolean known = ClientState.knows(i);
			double a = Math.PI * 2 * i / count - Math.PI / 2;
			float x = cx + (float) Math.cos(a) * (RADIUS + 36);
			float y = cy + (float) Math.sin(a) * RADIUS;
			boolean hot = i == hovered && known;
			Draw.plaque(g, x - 44, y - 13, 88, 26, hot ? 0xFF4A3670 : Draw.PLUM,
				hot ? Draw.BRASS : i == ClientState.get().selected() ? Draw.TEAL : Draw.BRASS_DARK);
			Draw.gem(g, x - 34, y, 5, skill.element());
			g.drawString(font, skill.label(), (int) x - 25, (int) y - 9, known ? Draw.IVORY : Draw.MUTED, false);
			Component sub = known ? Component.translatable("screen.personacraft.cost", skill.cost())
				: Component.translatable("screen.personacraft.locked", learned.level());
			g.drawString(font, sub, (int) x - 25, (int) y + 2, known ? Draw.TEAL : Draw.MUTED, false);
		}
		if (ClientState.get().owned().size() > 1) {
			Draw.centered(g, Component.translatable("screen.personacraft.wheel.scroll"), cx, cy - RADIUS - 26, Draw.MUTED, 1);
		}
		g.pose().popPose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
