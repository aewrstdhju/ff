package ru.lesforest.entity;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import ru.lesforest.LesForest;

public class ModEntities {
	private static final ResourceKey<EntityType<?>> ROOTMAN_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, LesForest.id("rootman"));

	public static final EntityType<RootmanEntity> ROOTMAN = Registry.register(BuiltInRegistries.ENTITY_TYPE, ROOTMAN_KEY,
			EntityType.Builder.<RootmanEntity>of(RootmanEntity::new, MobCategory.MONSTER)
					.sized(0.8F, 2.4F)
					.clientTrackingRange(10)
					.build(ROOTMAN_KEY));

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(ROOTMAN, RootmanEntity.createRootmanAttributes());
	}
}
