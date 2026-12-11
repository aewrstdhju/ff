package ru.lesforest.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import ru.lesforest.LesForest;
import ru.lesforest.entity.RootmanEntity;

public class RootmanRenderer extends MobRenderer<RootmanEntity, LivingEntityRenderState, RootmanModel> {
	private static final Identifier TEXTURE = LesForest.id("textures/entity/rootman.png");

	public RootmanRenderer(EntityRendererProvider.Context context) {
		super(context, new RootmanModel(context.bakeLayer(LesForestClient.ROOTMAN_LAYER)), 0.6F);
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	public Identifier getTextureLocation(LivingEntityRenderState state) {
		return TEXTURE;
	}
}
