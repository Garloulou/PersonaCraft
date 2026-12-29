package com.garlou.personacraft;

import com.garlou.personacraft.renderer.PersonaSummonRenderer;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.garlou.personacraft.ui.PersonaStatusScreen;
import com.garlou.personacraft.ui.PersonaToastOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonaCraftClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("personacraft-client");

	private static KeyMapping toggleHudKey;
	private static KeyMapping cycleSkillKey;
	private static KeyMapping toggleSummonPreviewKey;
	private static KeyMapping openStatusMenuKey;

	@Override
	public void onInitializeClient() {
		toggleHudKey = registerKey("key.personacraft.toggle_hud", GLFW.GLFW_KEY_V);
		cycleSkillKey = registerKey("key.personacraft.cycle_skill", GLFW.GLFW_KEY_R);
		toggleSummonPreviewKey = registerKey("key.personacraft.summon_preview", GLFW.GLFW_KEY_G);
		openStatusMenuKey = registerKey("key.personacraft.open_menu", GLFW.GLFW_KEY_P);

		HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> {
			PersonaHudOverlay.render(guiGraphics, deltaTracker);
			PersonaToastOverlay.render(guiGraphics, deltaTracker);
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHudKey.consumeClick()) {
				PersonaHudOverlay.toggleHud();
			}
			while (cycleSkillKey.consumeClick()) {
				PersonaHudOverlay.cycleSkill();
				playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 1.25f);
			}
			while (toggleSummonPreviewKey.consumeClick()) {
				PersonaHudOverlay.toggleDemoSummon();
				boolean summoned = PersonaHudOverlay.getSnapshot().summoned();
				PersonaToastOverlay.push(
					summoned ? "PERSONA SUMMONED!" : "PERSONA DISMISSED",
					PersonaHudOverlay.getSnapshot().activePersona() != null
						? PersonaHudOverlay.getSnapshot().activePersona().displayName()
						: "",
					summoned ? 0xFF3A86FF : 0xFFE63946
				);
				playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, summoned ? 1.15f : 0.85f);
			}
			while (openStatusMenuKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new PersonaStatusScreen());
				}
			}
			PersonaSummonRenderer.tick(client);
		});

		LOGGER.info("PersonaCraftClient initialized (Lane A - UI & Client)");
	}

	private static KeyMapping registerKey(String translationKey, int keyCode) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping(
			translationKey,
			InputConstants.Type.KEYSYM,
			keyCode,
			"category.personacraft"
		));
	}

	private static void playUiSound(Minecraft client, net.minecraft.sounds.SoundEvent sound, float pitch) {
		if (client.player != null) {
			client.player.playSound(sound, 0.55f, pitch);
		}
	}
}
