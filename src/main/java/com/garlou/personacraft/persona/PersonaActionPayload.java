package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C2S payload allowing Lane A keybinds/screens to trigger Lane B server actions.
 */
public record PersonaActionPayload(Action action, int arg) implements CustomPacketPayload {
	public enum Action {
		CAST_SELECTED,
		CYCLE_SKILL,
		SELECT_SKILL,
		TOGGLE_SUMMON,
		RESTORE,
		ALL_OUT_ATTACK,
		AWAKEN
	}

	public static final Type<PersonaActionPayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "persona_action")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, PersonaActionPayload> STREAM_CODEC = StreamCodec.of(
		(buf, payload) -> {
			buf.writeEnum(payload.action());
			buf.writeVarInt(payload.arg());
		},
		buf -> new PersonaActionPayload(buf.readEnum(Action.class), buf.readVarInt())
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
