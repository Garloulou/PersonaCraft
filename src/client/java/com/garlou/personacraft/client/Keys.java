package com.garlou.personacraft.client;

import com.garlou.personacraft.client.ui.MenuScreen;
import com.garlou.personacraft.client.ui.WheelScreen;
import com.garlou.personacraft.net.Net;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Quatre touches, aucune en conflit avec les touches par défaut de Minecraft 1.21.1. */
public final class Keys {
	public static final List<KeyMapping> ALL = new ArrayList<>();
	public static final KeyMapping CAST = key("cast", GLFW.GLFW_KEY_R);
	public static final KeyMapping WHEEL = key("wheel", GLFW.GLFW_KEY_G);
	public static final KeyMapping FINALE = key("finale", GLFW.GLFW_KEY_V);
	public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);

	private Keys() {
	}

	private static KeyMapping key(String name, int code) {
		KeyMapping mapping = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.personacraft." + name, code, "category.personacraft"));
		ALL.add(mapping);
		return mapping;
	}

	public static void register() {
	}

	static void tick(Minecraft mc) {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		while (CAST.consumeClick()) {
			ClientState.send(Net.Action.Kind.CAST, "");
		}
		while (FINALE.consumeClick()) {
			// Accroupi : passe l'Encore à un allié.
			ClientState.send(mc.player.isShiftKeyDown() ? Net.Action.Kind.RELAY : Net.Action.Kind.FINALE, "");
		}
		while (MENU.consumeClick()) {
			mc.setScreen(new MenuScreen(MenuScreen.Tab.MASKS));
		}
		while (WHEEL.consumeClick()) {
			if (ClientState.awakened()) {
				mc.setScreen(new WheelScreen());
			}
		}
	}
}
