package com.garlou.personacraft.persona;

import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared StreamCodec helpers for PersonaCraft contract records.
 */
public final class PersonaCodecUtil {
	private PersonaCodecUtil() {
	}

	public static void writeSkillData(RegistryFriendlyByteBuf buf, SkillData skill) {
		buf.writeUtf(skill.id());
		buf.writeUtf(skill.displayName());
		buf.writeEnum(skill.element());
		buf.writeVarInt(skill.spCost());
		buf.writeVarInt(skill.cooldownTicks());
		buf.writeBoolean(skill.unlocked());
	}

	public static SkillData readSkillData(RegistryFriendlyByteBuf buf) {
		return new SkillData(
			buf.readUtf(),
			buf.readUtf(),
			buf.readEnum(Element.class),
			buf.readVarInt(),
			buf.readVarInt(),
			buf.readBoolean()
		);
	}

	public static void writePersonaData(RegistryFriendlyByteBuf buf, PersonaData persona) {
		buf.writeUtf(persona.id());
		buf.writeUtf(persona.displayName());
		buf.writeEnum(persona.arcana());
		buf.writeVarInt(persona.level());
		buf.writeVarInt(persona.currentXp());
		buf.writeVarInt(persona.nextLevelXp());
		buf.writeVarInt(persona.skills().size());
		for (SkillData skill : persona.skills()) {
			writeSkillData(buf, skill);
		}
	}

	public static PersonaData readPersonaData(RegistryFriendlyByteBuf buf) {
		String id = buf.readUtf();
		String displayName = buf.readUtf();
		Arcana arcana = buf.readEnum(Arcana.class);
		int level = buf.readVarInt();
		int currentXp = buf.readVarInt();
		int nextLevelXp = buf.readVarInt();
		int skillCount = buf.readVarInt();
		List<SkillData> skills = new ArrayList<>(skillCount);
		for (int i = 0; i < skillCount; i++) {
			skills.add(readSkillData(buf));
		}
		return new PersonaData(id, displayName, arcana, level, currentXp, nextLevelXp, skills);
	}
}
