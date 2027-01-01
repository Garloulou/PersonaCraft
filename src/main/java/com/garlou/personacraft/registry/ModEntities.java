package com.garlou.personacraft.registry;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.entity.PersonaEntity;
import com.garlou.personacraft.entity.ShadowMob;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
	public static final EntityType<PersonaEntity> PERSONA = register("persona",
		EntityType.Builder.<PersonaEntity>of(PersonaEntity::new, MobCategory.MISC).sized(0.8f, 2.2f).noSave().noSummon().fireImmune()
			.clientTrackingRange(6).updateInterval(20));
	public static final EntityType<ShadowMob> RIMELING = register("rimeling",
		EntityType.Builder.<ShadowMob>of(ShadowMob::new, MobCategory.MONSTER).sized(0.9f, 1.4f).eyeHeight(1f));
	public static final EntityType<ShadowMob> CINDERBELL = register("cinderbell",
		EntityType.Builder.<ShadowMob>of(ShadowMob::new, MobCategory.MONSTER).sized(0.9f, 1.7f).eyeHeight(1.3f).fireImmune());
	/** Mini-boss du Bal des Ombres ; n'apparaît pas dans la nature. */
	public static final EntityType<ShadowMob> SLAGLING = register("slagling",
		EntityType.Builder.<ShadowMob>of(ShadowMob::new, MobCategory.MONSTER).sized(1.5f, 2.3f).eyeHeight(1.7f).fireImmune());

	private ModEntities() {
	}

	private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, PersonaCraft.id(name), builder.build());
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(RIMELING, ShadowMob.attributes(30, 4, 0.25));
		FabricDefaultAttributeRegistry.register(CINDERBELL, ShadowMob.attributes(26, 5, 0.23));
		FabricDefaultAttributeRegistry.register(SLAGLING, ShadowMob.attributes(110, 7, 0.27));

		SpawnPlacements.register(RIMELING, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
		SpawnPlacements.register(CINDERBELL, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);

		// À titre de repère, un zombie a un poids de 95.
		var overworld = BiomeSelectors.foundInOverworld().and(BiomeSelectors.excludeByKey(Biomes.MUSHROOM_FIELDS, Biomes.DEEP_DARK));
		BiomeModifications.addSpawn(overworld, MobCategory.MONSTER, RIMELING, 35, 1, 2);
		BiomeModifications.addSpawn(overworld.and(BiomeSelectors.tag(ConventionalBiomeTags.IS_COLD_OVERWORLD)), MobCategory.MONSTER, RIMELING, 40, 1, 3);
		BiomeModifications.addSpawn(overworld, MobCategory.MONSTER, CINDERBELL, 25, 1, 2);
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.NETHER_WASTES), MobCategory.MONSTER, CINDERBELL, 20, 1, 2);
	}
}
