package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C2S payload allowing Lane A UI screens (Equip / Velvet Fusion) to equip or fuse Personas by ID.
 */
public record PersonaManagePayload(Mode mode, String primaryId, String secondaryId) implements CustomPacketPayload {
	public enum Mode {
		EQUIP,
		FUSE
	}

	public static final Type<PersonaManagePayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "persona_manage")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, PersonaManagePayload> STREAM_CODEC = StreamCodec.of(
		(buf, payload) -> {
			buf.writeEnum(payload.mode());
			buf.writeUtf(payload.primaryId() != null ? payload.primaryId() : "");
			buf.writeUtf(payload.secondaryId() != null ? payload.secondaryId() : "");
		},
		buf -> new PersonaManagePayload(buf.readEnum(Mode.class), buf.readUtf(), buf.readUtf())
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
