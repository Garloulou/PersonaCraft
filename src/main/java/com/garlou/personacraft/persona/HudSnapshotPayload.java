package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C network payload carrying a {@link HudSnapshot} from Lane B (server) to Lane A (client).
 */
public record HudSnapshotPayload(HudSnapshot snapshot) implements CustomPacketPayload {
	public static final Type<HudSnapshotPayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "hud_snapshot")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, HudSnapshotPayload> STREAM_CODEC = StreamCodec.of(
		HudSnapshotPayload::write,
		HudSnapshotPayload::read
	);

	private static void write(RegistryFriendlyByteBuf buf, HudSnapshotPayload payload) {
		HudSnapshot s = payload.snapshot();
		PersonaData p = s.activePersona();
		buf.writeBoolean(p != null);
		if (p != null) {
			PersonaCodecUtil.writePersonaData(buf, p);
		}
		buf.writeVarInt(s.hp());
		buf.writeVarInt(s.maxHp());
		buf.writeVarInt(s.sp());
		buf.writeVarInt(s.maxSp());
		buf.writeVarInt(s.selectedSkillIndex());
		buf.writeBoolean(s.summoned());
		buf.writeVarInt(s.oneMoreTicks());
	}

	private static HudSnapshotPayload read(RegistryFriendlyByteBuf buf) {
		PersonaData persona = buf.readBoolean() ? PersonaCodecUtil.readPersonaData(buf) : null;
		HudSnapshot snapshot = new HudSnapshot(
			persona,
			buf.readVarInt(),
			buf.readVarInt(),
			buf.readVarInt(),
			buf.readVarInt(),
			buf.readVarInt(),
			buf.readBoolean(),
			buf.readVarInt()
		);
		return new HudSnapshotPayload(snapshot);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
