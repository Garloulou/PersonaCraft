package com.garlou.personacraft;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.persona.HudSnapshotPayload;
import com.garlou.personacraft.renderer.PersonaSummonRenderer;
import com.garlou.personacraft.ui.PersonaCutInOverlay;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.garlou.personacraft.ui.PersonaStatusScreen;
import com.garlou.personacraft.ui.PersonaTargetOverlay;
import com.garlou.personacraft.ui.PersonaToastOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
	private static KeyMapping toggleSummonKey;
	private static KeyMapping openStatusMenuKey;
	private static KeyMapping castSkillKey;

	@Override
	public void onInitializeClient() {
		toggleHudKey = registerKey("key.personacraft.toggle_hud", GLFW.GLFW_KEY_V);
		cycleSkillKey = registerKey("key.personacraft.cycle_skill", GLFW.GLFW_KEY_R);
		toggleSummonKey = registerKey("key.personacraft.summon_preview", GLFW.GLFW_KEY_G);
		openStatusMenuKey = registerKey("key.personacraft.open_menu", GLFW.GLFW_KEY_P);
		castSkillKey = registerKey("key.personacraft.cast_skill", GLFW.GLFW_KEY_C);

		ClientPlayNetworking.registerGlobalReceiver(HudSnapshotPayload.TYPE, (payload, context) ->
			context.client().execute(() -> handleLiveSnapshot(context.client(), payload.snapshot()))
		);

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			PersonaHudOverlay.update(HudSnapshot.empty())
		);

		HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> {
			PersonaHudOverlay.render(guiGraphics, deltaTracker);
			PersonaTargetOverlay.render(guiGraphics, deltaTracker);
			PersonaToastOverlay.render(guiGraphics, deltaTracker);
			PersonaCutInOverlay.render(guiGraphics, deltaTracker);
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHudKey.consumeClick()) {
				PersonaHudOverlay.toggleHud();
			}
			while (cycleSkillKey.consumeClick()) {
				handleCycleSkill(client);
			}
			while (toggleSummonKey.consumeClick()) {
				handleToggleSummon(client);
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

	private static void handleLiveSnapshot(Minecraft client, HudSnapshot next) {
		boolean hadLive = PersonaHudOverlay.isLiveData();
		HudSnapshot prev = PersonaHudOverlay.getSnapshot();
		PersonaHudOverlay.update(next);

		if (!hadLive || next == null || next.activePersona() == null) {
			return;
		}

		PersonaData nextPersona = next.activePersona();
		if (!prev.summoned() && next.summoned()) {
			PersonaToastOverlay.push("PERSONA SUMMONED!", nextPersona.displayName(), 0xFF3A86FF);
			playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, 1.15f);
		} else if (prev.summoned() && !next.summoned()) {
			PersonaToastOverlay.push("PERSONA DISMISSED", nextPersona.displayName(), 0xFFE63946);
			playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f);
		}

		if (prev.oneMoreTicks() <= 0 && next.oneMoreTicks() > 0) {
			PersonaToastOverlay.push("1 MORE!", "Weakness Hit!", 0xFFFACC15);
			playUiSound(client, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f);
		}

		if (prev.activePersona() != null && nextPersona.level() > prev.activePersona().level()) {
			PersonaToastOverlay.push("LEVEL UP!", nextPersona.displayName() + " LV." + nextPersona.level(), 0xFF4ADE80);
			playUiSound(client, SoundEvents.PLAYER_LEVELUP, 1.1f);
		}
	}

	private static void handleCycleSkill(Minecraft client) {
		if (PersonaHudOverlay.isLiveData() && client.player != null) {
			HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
			if (snapshot.activePersona() != null && !snapshot.activePersona().skills().isEmpty()) {
				int nextIndex = (snapshot.selectedSkillIndex() + 1) % snapshot.activePersona().skills().size();
				client.player.connection.sendCommand("persona skill select " + nextIndex);
			}
		} else {
			PersonaHudOverlay.cycleSkill();
		}
		playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 1.25f);
	}

	private static void handleToggleSummon(Minecraft client) {
		if (PersonaHudOverlay.isLiveData() && client.player != null) {
			client.player.connection.sendCommand("persona summon");
			return;
		}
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

		if (PersonaHudOverlay.isLiveData() && client.player != null) {
			client.player.connection.sendCommand("persona skill cast");
		}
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
