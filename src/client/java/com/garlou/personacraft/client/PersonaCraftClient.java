package com.garlou.personacraft.client;

import com.garlou.personacraft.client.model.GeoModels;
import com.garlou.personacraft.client.render.HitNumbers;
import com.garlou.personacraft.client.render.PersonaRenderer;
import com.garlou.personacraft.client.render.ShadowRenderer;
import com.garlou.personacraft.client.ui.Hud;
import com.garlou.personacraft.client.ui.MenuScreen;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.registry.ModEntities;
import com.garlou.personacraft.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResultHolder;

public class PersonaCraftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Keys.register();
		GeoModels.register();
		EntityRendererRegistry.register(ModEntities.PERSONA, PersonaRenderer::new);
		EntityRendererRegistry.register(ModEntities.RIMELING, c -> new ShadowRenderer(c, "rimeling"));
		EntityRendererRegistry.register(ModEntities.CINDERBELL, c -> new ShadowRenderer(c, "cinderbell"));
		EntityRendererRegistry.register(ModEntities.SLAGLING, c -> new ShadowRenderer(c, "slagling"));

		ClientPlayNetworking.registerGlobalReceiver(Net.Sync.TYPE, (sync, context) -> ClientState.accept(sync));
		ClientPlayNetworking.registerGlobalReceiver(Net.Callout.TYPE, (callout, context) -> Hud.push(callout));
		ClientPlayNetworking.registerGlobalReceiver(Net.Hit.TYPE, (hit, context) -> HitNumbers.add(hit));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			ClientState.accept(Net.Sync.EMPTY);
			Hud.clear();
			HitNumbers.clear();
		}));

		HudRenderCallback.EVENT.register(Hud::render);
		WorldRenderEvents.AFTER_ENTITIES.register(HitNumbers::render);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			Keys.tick(mc);
			if (!mc.isPaused()) {
				ClientState.tick();
				Hud.tick(mc);
				HitNumbers.tick();
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide && player.getItemInHand(hand).is(ModItems.LOGE_KEY)) {
				Minecraft.getInstance().setScreen(new MenuScreen(MenuScreen.Tab.LODGE));
			}
			return InteractionResultHolder.pass(player.getItemInHand(hand));
		});
	}
}
