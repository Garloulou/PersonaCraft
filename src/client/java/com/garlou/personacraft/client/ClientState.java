package com.garlou.personacraft.client;

import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Personas;
import com.garlou.personacraft.persona.Skill;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Dernier état reçu du serveur. Les durées sont décomptées localement entre deux synchronisations. */
public final class ClientState {
	private static Net.Sync sync = Net.Sync.EMPTY;
	private static int age;

	private ClientState() {
	}

	public static void accept(Net.Sync next) {
		sync = next;
		age = 0;
	}

	public static void tick() {
		age++;
	}

	public static Net.Sync get() {
		return sync;
	}

	public static boolean awakened() {
		return persona() != null;
	}

	public static Persona persona() {
		return Personas.get(sync.active());
	}

	public static int level(String id) {
		int[] progress = sync.owned().get(id);
		return progress == null ? 0 : progress[0];
	}

	public static boolean knows(int index) {
		return awakened() && index < persona().skills().size() && persona().skills().get(index).level() <= level(sync.active());
	}

	public static Skill selected() {
		return knows(sync.selected()) ? persona().skills().get(sync.selected()).skill() : null;
	}

	public static int encore() {
		return Math.max(0, sync.encore() - age);
	}

	public static int cooldown(Skill skill) {
		return encore() > 0 ? 0 : Math.max(0, sync.cooldowns().getOrDefault(skill.id(), 0) - age);
	}

	public static void send(Net.Action.Kind kind, String arg) {
		if (ClientPlayNetworking.canSend(Net.Action.TYPE)) {
			ClientPlayNetworking.send(new Net.Action(kind, arg));
		}
	}
}
