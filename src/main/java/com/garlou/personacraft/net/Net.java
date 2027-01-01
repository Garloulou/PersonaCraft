package com.garlou.personacraft.net;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.PlayerPersona;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tous les paquets du mod. Le client n'envoie que des intentions : le serveur valide tout. */
public final class Net {
	private Net() {
	}

	/** État complet, envoyé seulement quand il change. Les durées sont des ticks restants, décomptés par le client. */
	public record Sync(Map<String, int[]> owned, String active, int focus, int maxFocus, int selected,
					   Map<String, Integer> cooldowns, int encore, boolean finale) implements CustomPacketPayload {
		public static final Sync EMPTY = new Sync(Map.of(), "", 0, 0, 0, Map.of(), 0, false);
		public static final Type<Sync> TYPE = new Type<>(PersonaCraft.id("sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of(Sync::write, Sync::read);

		public static Sync of(PlayerPersona s, long now) {
			Map<String, int[]> owned = new LinkedHashMap<>();
			s.owned.forEach((id, p) -> owned.put(id, new int[]{p.level, p.xp, p.needed()}));
			Map<String, Integer> cooldowns = new LinkedHashMap<>();
			s.cooldownEnd.forEach((id, end) -> {
				if (end > now) {
					cooldowns.put(id, (int) (end - now));
				}
			});
			return new Sync(owned, s.active, s.focus, s.maxFocus(), s.selected, cooldowns,
				(int) Math.max(0, s.encoreEnd - now), s.finaleReady);
		}

		private static void write(RegistryFriendlyByteBuf buf, Sync s) {
			buf.writeMap(s.owned, (b, k) -> b.writeUtf(k), (b, v) -> b.writeVarIntArray(v));
			buf.writeUtf(s.active);
			buf.writeVarInt(s.focus);
			buf.writeVarInt(s.maxFocus);
			buf.writeVarInt(s.selected);
			buf.writeMap(s.cooldowns, (b, k) -> b.writeUtf(k), (b, v) -> b.writeVarInt(v));
			buf.writeVarInt(s.encore);
			buf.writeBoolean(s.finale);
		}

		private static Sync read(RegistryFriendlyByteBuf buf) {
			return new Sync(buf.readMap(LinkedHashMap::new, b -> b.readUtf(), b -> b.readVarIntArray(3)), buf.readUtf(),
				buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
				buf.readMap(LinkedHashMap::new, b -> b.readUtf(), b -> b.readVarInt()), buf.readVarInt(), buf.readBoolean());
		}

		@Override
		public Type<Sync> type() {
			return TYPE;
		}
	}

	/** Annonce à l'écran ; big = bandeau plein écran réservé au Grand Final et à l'éveil. */
	public record Callout(Component title, Component detail, int color, boolean big) implements CustomPacketPayload {
		public static final Type<Callout> TYPE = new Type<>(PersonaCraft.id("callout"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Callout> CODEC = StreamCodec.of((buf, c) -> {
			ComponentSerialization.STREAM_CODEC.encode(buf, c.title);
			ComponentSerialization.STREAM_CODEC.encode(buf, c.detail);
			buf.writeInt(c.color);
			buf.writeBoolean(c.big);
		}, buf -> new Callout(ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
			buf.readInt(), buf.readBoolean()));

		@Override
		public Type<Callout> type() {
			return TYPE;
		}
	}

	/** Chiffre flottant au-dessus d'une cible. */
	public record Hit(int entity, float amount, Kind kind, int color) implements CustomPacketPayload {
		public enum Kind { NORMAL, WEAK, CRITICAL, RESIST, BLOCK, HEAL }

		public static final Type<Hit> TYPE = new Type<>(PersonaCraft.id("hit"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Hit> CODEC = StreamCodec.of((buf, h) -> {
			buf.writeVarInt(h.entity);
			buf.writeFloat(h.amount);
			buf.writeEnum(h.kind);
			buf.writeInt(h.color);
		}, buf -> new Hit(buf.readVarInt(), buf.readFloat(), buf.readEnum(Kind.class), buf.readInt()));

		@Override
		public Type<Hit> type() {
			return TYPE;
		}
	}

	public record Action(Kind kind, String arg) implements CustomPacketPayload {
		/** arg : index pour SELECT, id de double pour EQUIP, id du résultat pour FUSE, sinon vide. */
		public enum Kind { CAST, SELECT, EQUIP, FINALE, RELAY, FUSE }

		public static final Type<Action> TYPE = new Type<>(PersonaCraft.id("action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of((buf, a) -> {
			buf.writeEnum(a.kind);
			buf.writeUtf(a.arg, 64);
		}, buf -> new Action(buf.readEnum(Kind.class), buf.readUtf(64)));

		@Override
		public Type<Action> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(Sync.TYPE, Sync.CODEC);
		PayloadTypeRegistry.playS2C().register(Callout.TYPE, Callout.CODEC);
		PayloadTypeRegistry.playS2C().register(Hit.TYPE, Hit.CODEC);
		PayloadTypeRegistry.playC2S().register(Action.TYPE, Action.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (action, context) ->
			PersonaService.handle(context.player(), action));
	}
}
