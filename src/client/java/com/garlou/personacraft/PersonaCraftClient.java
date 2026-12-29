package com.garlou.personacraft;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.renderer.PersonaSummonRenderer;
import com.garlou.personacraft.ui.PersonaCutInOverlay;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.garlou.personacraft.ui.PersonaStatusScreen;
import com.garlou.personacraft.ui.PersonaToastOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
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
	private static KeyMapping castSkillKey;

	@Override
	public void onInitializeClient() {
		toggleHudKey = registerKey("key.personacraft.toggle_hud", GLFW.GLFW_KEY_V);
		cycleSkillKey = registerKey("key.personacraft.cycle_skill", GLFW.GLFW_KEY_R);
		toggleSummonPreviewKey = registerKey("key.personacraft.summon_preview", GLFW.GLFW_KEY_G);
		openStatusMenuKey = registerKey("key.personacraft.open_menu", GLFW.GLFW_KEY_P);
		castSkillKey = registerKey("key.personacraft.cast_skill", GLFW.GLFW_KEY_C);

		HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> {
			PersonaHudOverlay.render(guiGraphics, deltaTracker);
			PersonaToastOverlay.render(guiGraphics, deltaTracker);
			PersonaCutInOverlay.render(guiGraphics, deltaTracker);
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
			while (castSkillKey.consumeClick()) {
				handleCastSkill(client);
			}
			PersonaSummonRenderer.tick(client);
		});

		LOGGER.info("PersonaCraftClient initialized (Lane A - UI & Client)");
	}

	private static void handleCastSkill(Minecraft client) {
		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (snapshot.activePersona() == null) {
			return;
		}
		if (!snapshot.summoned()) {
			PersonaToastOverlay.push("STANDBY", "Press [G] to Summon Persona", 0xFFE63946);
			playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f);
			return;
		}
		List<SkillData> skills = snapshot.activePersona().skills();
		if (skills.isEmpty()) {
			return;
		}
		int idx = Math.clamp(snapshot.selectedSkillIndex(), 0, skills.size() - 1);
		SkillData skill = skills.get(idx);
		PersonaCutInOverlay.trigger(snapshot.activePersona(), skill);
		PersonaSummonRenderer.triggerSkillFx(client, skill.element());
		playUiSound(client, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.35f);
	}

	private static KeyMapping registerKey(String translationKey, int keyCode) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping(
			translationKey,
			InputConstants.Type.KEYSYM,
			keyCode,
			"category.personacraft"
		));
	}

	private static void playUiSound(Minecraft client, SoundEvent sound, float pitch) {
		if (client.player != null) {
			client.player.playSound(sound, 0.55f, pitch);
		}
	}
}
