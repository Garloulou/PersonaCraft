package com.garlou.personacraft.persona;

import net.minecraft.network.chat.Component;

public enum Element {
	PHYSICAL(0xFFE8D9BF), FIRE(0xFFFF8A3D), ICE(0xFF8FE3F2), SHADOW(0xFFB07BE0), LIGHT(0xFFFFE48A),
	ALMIGHTY(0xFFFFFFFF), SUPPORT(0xFF7BE0A4);

	public final int color;

	Element(int color) {
		this.color = color;
	}

	public Component label() {
		return Component.translatable("element.personacraft." + name().toLowerCase());
	}
}
