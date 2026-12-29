package com.garlou.personacraft.item;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.persona.PersonaRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry for all {@link PersonaMaskItem}s — one per Persona in {@link PersonaRegistry}.
 */
public final class PersonaMaskRegistry {

	/** All registered mask items, keyed by persona id. */
	private static final Map<String, PersonaMaskItem> MASKS = new LinkedHashMap<>();

	/** Creative tab for all PersonaCraft items. */
	public static final ResourceKey<net.minecraft.world.item.CreativeModeTab> TAB_KEY =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB,
			ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "personacraft"));

	private PersonaMaskRegistry() {}

	public static void register() {
		// Register one mask per Persona
		PersonaRegistry.all().forEach(persona -> {
			String id = persona.id();
			PersonaMaskItem mask = new PersonaMaskItem(id,
				new Item.Properties());
			ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "mask_" + id);
			Registry.register(BuiltInRegistries.ITEM, rl, mask);
			MASKS.put(id, mask);
		});

		// Register creative tab
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY,
			FabricItemGroup.builder()
				.title(Component.literal("PersonaCraft"))
				.icon(() -> MASKS.containsKey("arsene")
					? new ItemStack(MASKS.get("arsene"))
					: ItemStack.EMPTY)
				.displayItems((params, output) ->
					MASKS.values().forEach(mask -> output.accept(new ItemStack(mask)))
				)
				.build()
		);
	}

	public static Optional<PersonaMaskItem> get(String personaId) {
		return Optional.ofNullable(MASKS.get(personaId));
	}

	public static Map<String, PersonaMaskItem> all() {
		return java.util.Collections.unmodifiableMap(MASKS);
	}
}
