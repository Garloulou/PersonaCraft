package com.garlou.personacraft;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import com.garlou.personacraft.entity.ShadowRegistry;
import com.garlou.personacraft.item.PersonaMaskItem;
import com.garlou.personacraft.persona.HudSnapshotPayload;
import com.garlou.personacraft.persona.PersonaActionPayload;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.PersonaItems;
import com.garlou.personacraft.persona.SkillCutInPayload;
import com.garlou.personacraft.persona.ToastPayload;
import com.garlou.personacraft.renderer.PersonaSummonRenderer;
import com.garlou.personacraft.renderer.ShadowEntityRenderer;
import com.garlou.personacraft.ui.PersonaCutInOverlay;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.garlou.personacraft.ui.PersonaStatusScreen;
import com.garlou.personacraft.ui.PersonaTargetOverlay;
import com.garlou.personacraft.ui.PersonaToastOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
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
	private static KeyMapping allOutAttackKey;
	private static KeyMapping batonPassKey;

	@Override
	public void onInitializeClient() {
		toggleHudKey = registerKey("key.personacraft.toggle_hud", GLFW.GLFW_KEY_V);
		cycleSkillKey = registerKey("key.personacraft.cycle_skill", GLFW.GLFW_KEY_R);
		toggleSummonKey = registerKey("key.personacraft.summon_preview", GLFW.GLFW_KEY_G);
		openStatusMenuKey = registerKey("key.personacraft.open_menu", GLFW.GLFW_KEY_P);
		castSkillKey = registerKey("key.personacraft.cast_skill", GLFW.GLFW_KEY_C);
		allOutAttackKey = registerKey("key.personacraft.all_out_attack", GLFW.GLFW_KEY_X);
		batonPassKey = registerKey("key.personacraft.baton_pass", GLFW.GLFW_KEY_B);

		EntityRendererRegistry.register(ShadowRegistry.SHADOW_BERITH, ShadowEntityRenderer::new);
		EntityRendererRegistry.register(ShadowRegistry.SHADOW_AIGLE, ShadowEntityRenderer::new);
		EntityRendererRegistry.register(ShadowRegistry.SHADOW_BLACK, ShadowEntityRenderer::new);

		ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
			if (stack.is(PersonaItems.PHANTOM_MASK)) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.personacraft.phantom_mask"));
			} else if (stack.is(PersonaItems.VELVET_SP_DROP)) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.personacraft.velvet_sp_drop"));
			} else if (stack.is(PersonaItems.VELVET_SKILL_CARD)) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.personacraft.velvet_skill_card"));
			} else if (stack.is(PersonaItems.VELVET_KEY)) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.personacraft.velvet_key"));
			} else if (stack.getItem() instanceof PersonaMaskItem mask) {
				lines.add(net.minecraft.network.chat.Component.translatable("tooltip.personacraft.persona_mask", mask.getPersonaId().toUpperCase()));
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(HudSnapshotPayload.TYPE, (payload, context) ->
			context.client().execute(() -> handleLiveSnapshot(context.client(), payload.snapshot()))
		);

		ClientPlayNetworking.registerGlobalReceiver(ToastPayload.TYPE, (payload, context) ->
			context.client().execute(() ->
				PersonaToastOverlay.push(payload.title(), payload.subtitle(), payload.accentColor())
			)
		);

		ClientPlayNetworking.registerGlobalReceiver(SkillCutInPayload.TYPE, (payload, context) ->
			context.client().execute(() -> {
				PersonaCutInOverlay.trigger(payload.persona(), payload.skill());
				PersonaSummonRenderer.triggerSkillFx(context.client(), payload.skill().element());
				playElementSound(context.client(), payload.skill().element());
			})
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
		WorldRenderEvents.AFTER_TRANSLUCENT.register(PersonaSummonRenderer::renderWorldHalo);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHudKey.consumeClick()) {
				boolean shift = client.player != null && client.player.isShiftKeyDown();
				if (shift) {
					PersonaHudOverlay.toggleHudCorner();
				} else {
					PersonaHudOverlay.toggleHud();
				}
				playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), shift ? 1.1f : 0.95f);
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
			while (allOutAttackKey.consumeClick()) {
				handleAllOutAttack(client);
			}
			while (batonPassKey.consumeClick()) {
				handleBatonPass(client);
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
			playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, 1.15f);
		} else if (prev.summoned() && !next.summoned()) {
			playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f);
		}

		if (prev.oneMoreTicks() <= 0 && next.oneMoreTicks() > 0) {
			PersonaSummonRenderer.triggerOneMoreBurst(client);
			playUiSound(client, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f);
		}

		if (prev.activePersona() != null && !nextPersona.id().equals(prev.activePersona().id())) {
			playUiSound(client, SoundEvents.ENCHANTMENT_TABLE_USE, 1.25f);
		}

		if (prev.activePersona() != null && nextPersona.level() > prev.activePersona().level()) {
			PersonaSummonRenderer.triggerLevelUpBurst(client);
			playUiSound(client, SoundEvents.PLAYER_LEVELUP, 1.1f);
		}
	}

	private static void handleCycleSkill(Minecraft client) {
		boolean reverse = client.player != null && client.player.isShiftKeyDown();
		if (reverse) {
			HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
			if (snapshot.activePersona() != null && !snapshot.activePersona().skills().isEmpty()) {
				int size = snapshot.activePersona().skills().size();
				int prevIdx = Math.floorMod(snapshot.selectedSkillIndex() - 1, size);
				if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
					ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.SELECT_SKILL, prevIdx));
				} else {
					PersonaHudOverlay.selectSkill(prevIdx);
				}
			}
		} else if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
			ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.CYCLE_SKILL, 0));
		} else {
			PersonaHudOverlay.cycleSkill();
		}
		playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), reverse ? 1.05f : 1.25f);
	}

	private static void handleToggleSummon(Minecraft client) {
		if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
			ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.TOGGLE_SUMMON, 0));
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
		if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
			ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.CAST_SELECTED, 0));
			playUiSound(client, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.35f);
			return;
		}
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
		playElementSound(client, skill.element());
	}

	private static void handleAllOutAttack(Minecraft client) {
		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (snapshot.oneMoreTicks() <= 0) {
			PersonaToastOverlay.push("ALL-OUT ATTACK", "Hit a Weakness (1 MORE!) first", 0xFF94A3B8);
			playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f);
			return;
		}
		PersonaCutInOverlay.triggerAllOutAttack(snapshot.activePersona());
		PersonaSummonRenderer.triggerAllOutBurst(client);
		playUiSound(client, SoundEvents.GENERIC_EXPLODE.value(), 1.1f);
		if (ClientPlayNetworking.canSend(PersonaActionPayload.TYPE)) {
			ClientPlayNetworking.send(new PersonaActionPayload(PersonaActionPayload.Action.ALL_OUT_ATTACK, 0));
		} else {
			PersonaToastOverlay.push("ALL-OUT ATTACK!", "Preview Finisher", 0xFFE63946);
		}
	}

	private static void handleBatonPass(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}
		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (snapshot.oneMoreTicks() <= 0) {
			PersonaToastOverlay.push("BATON PASS", "Requires 1 MORE! state", 0xFF94A3B8);
			playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f);
			return;
		}
		net.minecraft.world.entity.player.Player nearest = null;
		double bestDistSq = 24.0 * 24.0;
		for (net.minecraft.world.entity.player.Player candidate : client.level.players()) {
			if (candidate == client.player) {
				continue;
			}
			double dSq = client.player.distanceToSqr(candidate);
			if (dSq <= bestDistSq) {
				bestDistSq = dSq;
				nearest = candidate;
			}
		}
		if (nearest == null) {
			PersonaToastOverlay.push("BATON PASS", "No ally within 24m", 0xFFE63946);
			playUiSound(client, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f);
			return;
		}
		client.player.connection.sendCommand("persona baton " + nearest.getGameProfile().getName());
		PersonaToastOverlay.push("BATON PASS!", "-> " + nearest.getGameProfile().getName(), 0xFF3A86FF);
		playUiSound(client, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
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

	private static void playElementSound(Minecraft client, Element element) {
		SoundEvent sound = switch (element) {
			case FIRE -> SoundEvents.BLAZE_SHOOT;
			case ICE -> SoundEvents.GLASS_BREAK;
			case ELECTRIC -> SoundEvents.LIGHTNING_BOLT_IMPACT;
			case WIND -> SoundEvents.PHANTOM_FLAP;
			case PSYCHIC -> SoundEvents.ENDERMAN_TELEPORT;
			case NUCLEAR -> SoundEvents.BEACON_ACTIVATE;
			case BLESS -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case CURSE -> SoundEvents.WITHER_SHOOT;
			case ALMIGHTY -> SoundEvents.GENERIC_EXPLODE.value();
			case SUPPORT -> SoundEvents.EXPERIENCE_ORB_PICKUP;
			case PHYSICAL, GUN -> SoundEvents.PLAYER_ATTACK_CRIT;
		};
		playUiSound(client, sound, 1.15f);
	}

	public static boolean isOpenMenuKey(int keyCode, int scanCode) {
		return openStatusMenuKey != null && openStatusMenuKey.matches(keyCode, scanCode);
	}
}
