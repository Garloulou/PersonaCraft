package com.garlou.personacraft.entity;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.item.PersonaMaskItem;
import com.garlou.personacraft.item.PersonaMaskRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Registers all PersonaCraft Shadow entity types and wires them to their loot.
 */
public final class ShadowRegistry {

	public static EntityType<ShadowBerith> SHADOW_BERITH;
	public static EntityType<ShadowAigle>  SHADOW_AIGLE;
	public static EntityType<ShadowBlack>  SHADOW_BLACK;

	private ShadowRegistry() {}

	public static void register() {
		SHADOW_BERITH = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "shadow_berith"),
			FabricEntityTypeBuilder.<ShadowBerith>create(MobCategory.MONSTER, ShadowBerith::new)
				.dimensions(EntityDimensions.scalable(0.6f, 1.95f))
				.build()
		);
		SHADOW_AIGLE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "shadow_aigle"),
			FabricEntityTypeBuilder.<ShadowAigle>create(MobCategory.MONSTER, ShadowAigle::new)
				.dimensions(EntityDimensions.scalable(0.6f, 1.95f))
				.build()
		);
		SHADOW_BLACK = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "shadow_black"),
			FabricEntityTypeBuilder.<ShadowBlack>create(MobCategory.MONSTER, ShadowBlack::new)
				.dimensions(EntityDimensions.scalable(1.0f, 1.4f))
				.build()
		);
	}

	public static AttributeSupplier.Builder shadowAttributes() {
		return ShadowEntity.createBaseAttributes();
	}
}
