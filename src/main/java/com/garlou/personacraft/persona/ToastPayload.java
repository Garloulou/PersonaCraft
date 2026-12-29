package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C payload triggering a Velvet/Phantom callout toast on the client.
 */
public record ToastPayload(String title, String subtitle, int accentColor) implements CustomPacketPayload {
	public static final Type<ToastPayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "toast")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, ToastPayload> STREAM_CODEC = StreamCodec.of(
		(buf, payload) -> {
			buf.writeUtf(payload.title());
			buf.writeUtf(payload.subtitle());
			buf.writeInt(payload.accentColor());
		},
		buf -> new ToastPayload(buf.readUtf(), buf.readUtf(), buf.readInt())
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
