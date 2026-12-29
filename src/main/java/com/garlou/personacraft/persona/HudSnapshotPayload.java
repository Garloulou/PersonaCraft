package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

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
			buf.writeUtf(p.id());
			buf.writeUtf(p.displayName());
			buf.writeEnum(p.arcana());
			buf.writeVarInt(p.level());
			buf.writeVarInt(p.currentXp());
			buf.writeVarInt(p.nextLevelXp());
			buf.writeVarInt(p.skills().size());
			for (SkillData skill : p.skills()) {
				buf.writeUtf(skill.id());
				buf.writeUtf(skill.displayName());
				buf.writeEnum(skill.element());
				buf.writeVarInt(skill.spCost());
				buf.writeVarInt(skill.cooldownTicks());
				buf.writeBoolean(skill.unlocked());
			}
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
		PersonaData persona = null;
		if (buf.readBoolean()) {
			String id = buf.readUtf();
			String displayName = buf.readUtf();
			Arcana arcana = buf.readEnum(Arcana.class);
			int level = buf.readVarInt();
			int currentXp = buf.readVarInt();
			int nextLevelXp = buf.readVarInt();
			int skillCount = buf.readVarInt();
			List<SkillData> skills = new ArrayList<>(skillCount);
			for (int i = 0; i < skillCount; i++) {
				skills.add(new SkillData(
					buf.readUtf(),
					buf.readUtf(),
					buf.readEnum(Element.class),
					buf.readVarInt(),
					buf.readVarInt(),
					buf.readBoolean()
				));
			}
			persona = new PersonaData(id, displayName, arcana, level, currentXp, nextLevelXp, skills);
		}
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
