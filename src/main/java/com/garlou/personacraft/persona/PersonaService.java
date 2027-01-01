package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.combat.ShadowBall;
import com.garlou.personacraft.entity.PersonaEntity;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.registry.ModEntities;
import com.garlou.personacraft.registry.ModItems;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Point d'entrée serveur : progression, équipement, fusion, synchronisation. Le combat est dans CombatEngine. */
public final class PersonaService {
	public static final int GOLD = 0xFFE8B04A;
	public static final int TEAL = 0xFF66F0D8;
	private static final int FOCUS_REGEN_TICKS = 30;

	private PersonaService() {
	}

	public static PlayerPersona state(ServerPlayer player) {
		return PersonaStore.of(player.server).get(player.getUUID());
	}

	/** À appeler après toute modification de l'état. */
	public static void sync(ServerPlayer player) {
		PersonaStore.of(player.server).setDirty();
		if (ServerPlayNetworking.canSend(player, Net.Sync.TYPE)) {
			ServerPlayNetworking.send(player, Net.Sync.of(state(player), now(player)));
		}
	}

	public static long now(ServerPlayer player) {
		return player.server.overworld().getGameTime();
	}

	public static void callout(ServerPlayer player, Component title, Component detail, int color, boolean big) {
		if (ServerPlayNetworking.canSend(player, Net.Callout.TYPE)) {
			ServerPlayNetworking.send(player, new Net.Callout(title, detail, color, big));
		}
	}

	/** Refus d'action : message court au-dessus de la barre d'objets, jamais dans le chat. */
	public static void deny(ServerPlayer player, String key, Object... args) {
		player.displayClientMessage(Component.translatable("message.personacraft." + key, args), true);
	}

	public static void handle(ServerPlayer player, Net.Action action) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		PlayerPersona state = state(player);
		if (!state.awakened()) {
			deny(player, "not_awakened");
			return;
		}
		switch (action.kind()) {
			case CAST -> CombatEngine.cast(player);
			case FINALE -> CombatEngine.finale(player);
			case RELAY -> CombatEngine.relay(player);
			case EQUIP -> equip(player, action.arg());
			case FUSE -> fuse(player, action.arg());
			case SELECT -> {
				try {
					int index = Integer.parseInt(action.arg());
					if (state.knows(index)) {
						state.selected = index;
						sync(player);
					}
				} catch (NumberFormatException ignored) {
					// paquet invalide : ignoré
				}
			}
		}
	}

	private static void equip(ServerPlayer player, String id) {
		PlayerPersona state = state(player);
		if (!state.owned.containsKey(id) || id.equals(state.active)) {
			return;
		}
		state.equip(id);
		if (player.serverLevel().getEntity(state.actorId) instanceof PersonaEntity actor) {
			actor.discard();
		}
		summon(player, false);
		player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 1f, 1.3f);
		sync(player);
	}

	/** Gagne le double, ou de l'expérience s'il est déjà connu. */
	public static void unlock(ServerPlayer player, String id) {
		PlayerPersona state = state(player);
		Component name = Personas.get(id).label();
		boolean first = !state.awakened();
		if (state.unlock(id)) {
			callout(player, Component.translatable(first ? "callout.personacraft.awakened" : "callout.personacraft.new_persona"),
				name, TEAL, first);
			award(player, first ? "awakening" : "first_mask");
			player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 1.4f);
			if (first) {
				summon(player, true);
			}
		} else {
			PlayerPersona.Progress p = state.owned.get(id);
			String previous = state.active;
			state.active = id;
			int gained = state.addXp(p.needed());
			state.active = previous;
			state.focus = Math.min(state.focus, state.maxFocus());
			if (gained > 0) {
				callout(player, Component.translatable("callout.personacraft.level_up"),
					Component.translatable("callout.personacraft.level", name, p.level), GOLD, false);
			}
		}
		sync(player);
	}

	public static void addXp(ServerPlayer player, int amount) {
		PlayerPersona state = state(player);
		if (!state.awakened() || amount <= 0) {
			return;
		}
		int before = state.progress().level;
		if (state.addXp(amount) > 0) {
			int level = state.progress().level;
			Component detail = Component.translatable("callout.personacraft.level", state.persona().label(), level);
			for (Persona.Learned learned : state.persona().skills()) {
				if (learned.level() > before && learned.level() <= level) {
					detail = Component.translatable("callout.personacraft.learned", learned.skill().label());
				}
			}
			callout(player, Component.translatable("callout.personacraft.level_up"), detail, GOLD, false);
			player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
		}
		sync(player);
	}

	private static void fuse(ServerPlayer player, String result) {
		PlayerPersona state = state(player);
		Personas.Fusion fusion = Personas.FUSIONS.stream().filter(f -> f.result().equals(result)).findFirst().orElse(null);
		if (fusion == null || state.owned.containsKey(result)) {
			return;
		}
		PlayerPersona.Progress a = state.owned.get(fusion.first());
		PlayerPersona.Progress b = state.owned.get(fusion.second());
		if (!player.getInventory().contains(new ItemStack(ModItems.LOGE_KEY))) {
			deny(player, "need_key");
		} else if (a == null || b == null || a.level < fusion.minLevel() || b.level < fusion.minLevel()) {
			deny(player, "need_levels", fusion.minLevel());
		} else if (player.experienceLevel < fusion.xpLevels() && !player.hasInfiniteMaterials()) {
			deny(player, "need_xp", fusion.xpLevels());
		} else {
			if (!player.hasInfiniteMaterials()) {
				player.giveExperienceLevels(-fusion.xpLevels());
			}
			unlock(player, result);
			award(player, "fusion");
		}
	}

	/** Fait apparaître le double (ou prolonge sa présence) ; cast = joue le geste d'attaque. */
	public static void summon(ServerPlayer player, boolean cast) {
		PlayerPersona state = state(player);
		PersonaEntity actor;
		if (player.serverLevel().getEntity(state.actorId) instanceof PersonaEntity existing && existing.isAlive()) {
			actor = existing;
		} else {
			actor = new PersonaEntity(ModEntities.PERSONA, player.serverLevel());
			actor.bind(player, state.active);
			player.serverLevel().addFreshEntity(actor);
			state.actorId = actor.getId();
		}
		actor.keepAlive();
		if (cast) {
			actor.playCast();
		}
	}

	public static void award(ServerPlayer player, String advancement) {
		AdvancementHolder holder = player.server.getAdvancements().get(PersonaCraft.id(advancement));
		if (holder != null) {
			player.getAdvancements().award(holder, "done");
		}
	}

	public static void tick(MinecraftServer server) {
		CombatEngine.tick(server);
		ShadowBall.tick(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerPersona state = state(player);
			if (!state.awakened()) {
				continue;
			}
			boolean changed = false;
			if (server.getTickCount() % FOCUS_REGEN_TICKS == 0 && state.focus < state.maxFocus()) {
				state.addFocus(1);
				changed = true;
			}
			if (server.getTickCount() % 4 == 0) {
				boolean ready = CombatEngine.finaleReady(player);
				if (ready != state.finaleReady) {
					state.finaleReady = ready;
					changed = true;
				}
			}
			if (changed) {
				sync(player);
			}
		}
	}
}
