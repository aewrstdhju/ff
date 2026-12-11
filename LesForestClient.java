package ru.lesforest.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import ru.lesforest.LesForest;
import ru.lesforest.entity.ModEntities;

public class LesForestClient implements ClientModInitializer {
	public static final ModelLayerLocation ROOTMAN_LAYER = new ModelLayerLocation(LesForest.id("rootman"), "main");

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(ROOTMAN_LAYER, RootmanModel::createLayer);
		EntityRenderers.register(ModEntities.ROOTMAN, RootmanRenderer::new);
	}
}
