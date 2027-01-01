package com.garlou.personacraft.persona;

import net.minecraft.network.chat.Component;

/** power = dégâts de base (ou soin pour SUPPORT), en demi-cœurs. */
public record Skill(String id, Element element, int cost, float power, int cooldown, boolean area) {
	public Component label() {
		return Component.translatable("skill.personacraft." + id);
	}
}
