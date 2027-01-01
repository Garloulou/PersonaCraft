package com.garlou.personacraft.registry;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.combat.ShadowBall;
import com.garlou.personacraft.item.ActionItem;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.Personas;
import com.garlou.personacraft.persona.PlayerPersona;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.LinkedHashMap;
import java.util.Map;

/** Un objet = un seul rôle. Chaque action renvoie true si l'objet doit être consommé. */
public final class ModItems {
	private static final Map<String, Item> ALL = new LinkedHashMap<>();

	/** Éveille Vesper : point de départ obligatoire. */
	public static final Item BLANK_MASK = register("blank_mask", new ActionItem(1, player -> {
		if (PersonaService.state(player).awakened()) {
			PersonaService.deny(player, "already_awakened");
			return false;
		}
		PersonaService.unlock(player, Personas.STARTER);
		return true;
	}));
	/** Rend 25 Focus. */
	public static final Item FOCUS_DROP = register("focus_drop", new ActionItem(16, player -> {
		PlayerPersona state = PersonaService.state(player);
		if (!state.awakened() || state.focus >= state.maxFocus()) {
			PersonaService.deny(player, state.awakened() ? "focus_full" : "not_awakened");
			return false;
		}
		state.addFocus(25);
		PersonaService.sync(player);
		return true;
	}));
	/** À garder sur soi : autorise la fusion. Un clic droit ouvre la Loge (côté client). */
	public static final Item LOGE_KEY = register("loge_key", new ActionItem(1, player -> false));
	/** Lance le Bal des Ombres. */
	public static final Item INVITATION = register("invitation", new ActionItem(16, player -> {
		if (!PersonaService.state(player).awakened()) {
			PersonaService.deny(player, "not_awakened");
			return false;
		}
		return ShadowBall.start(player);
	}));

	static {
		for (Persona persona : Personas.all()) {
			register("mask_" + persona.id(), new ActionItem(16, player -> {
				if (!PersonaService.state(player).awakened()) {
					PersonaService.deny(player, "not_awakened");
					return false;
				}
				PersonaService.unlock(player, persona.id());
				return true;
			}));
		}
		egg("rimeling", ModEntities.RIMELING, 0x3F6F8F, 0xA9ECF5);
		egg("cinderbell", ModEntities.CINDERBELL, 0x4A4550, 0xFF8A2A);
		egg("slagling", ModEntities.SLAGLING, 0x241D27, 0xFFD24A);
	}

	private ModItems() {
	}

	private static Item register(String name, Item item) {
		ALL.put(name, item);
		return Registry.register(BuiltInRegistries.ITEM, PersonaCraft.id(name), item);
	}

	private static void egg(String name, EntityType<? extends Mob> type, int base, int spots) {
		register(name + "_spawn_egg", new SpawnEggItem(type, base, spots, new Item.Properties()));
	}

	public static Item mask(String personaId) {
		return ALL.get("mask_" + personaId);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, PersonaCraft.id("main"), FabricItemGroup.builder()
			.title(Component.translatable("itemGroup.personacraft"))
			.icon(() -> new ItemStack(mask(Personas.STARTER)))
			.displayItems((params, output) -> ALL.values().forEach(output::accept))
			.build());
	}
}
