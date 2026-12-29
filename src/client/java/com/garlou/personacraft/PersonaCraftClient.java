package com.garlou.personacraft;

import com.garlou.personacraft.renderer.PersonaSummonRenderer;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraftClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("personacraft-client");

	private static KeyMapping toggleHudKey;
	private static KeyMapping cycleSkillKey;
	private static KeyMapping toggleSummonPreviewKey;

	@Override
	public void onInitializeClient() {
		toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.personacraft.toggle_hud",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_V,
			"category.personacraft"
		));
		cycleSkillKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.personacraft.cycle_skill",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_R,
			"category.personacraft"
		));
		toggleSummonPreviewKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.personacraft.summon_preview",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_G,
			"category.personacraft"
		));

		HudRenderCallback.EVENT.register(PersonaHudOverlay::render);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHudKey.consumeClick()) {
				PersonaHudOverlay.toggleHud();
			}
			while (cycleSkillKey.consumeClick()) {
				PersonaHudOverlay.cycleSkill();
			}
			while (toggleSummonPreviewKey.consumeClick()) {
				PersonaHudOverlay.toggleDemoSummon();
			}
			PersonaSummonRenderer.tick(client);
		});

		LOGGER.info("PersonaCraftClient initialized (Lane A - UI & Client)");
	}
}
