package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C payload triggering the Phantom-style Skill Cut-In banner on the client.
 */
public record SkillCutInPayload(PersonaData persona, SkillData skill) implements CustomPacketPayload {
	public static final Type<SkillCutInPayload> TYPE = new Type<>(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "skill_cut_in")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, SkillCutInPayload> STREAM_CODEC = StreamCodec.of(
		(buf, payload) -> {
			PersonaCodecUtil.writePersonaData(buf, payload.persona());
			PersonaCodecUtil.writeSkillData(buf, payload.skill());
		},
		buf -> new SkillCutInPayload(
			PersonaCodecUtil.readPersonaData(buf),
			PersonaCodecUtil.readSkillData(buf)
		)
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
