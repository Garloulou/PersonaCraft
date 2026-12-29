package com.garlou.personacraft.renderer;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.entity.ShadowEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Lane A (PC1 - UI & Client) renderer for custom Shadow entities.
 */
public class ShadowEntityRenderer extends HumanoidMobRenderer<ShadowEntity, HumanoidModel<ShadowEntity>> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
		PersonaCraft.MOD_ID,
		"textures/entity/shadow_entity.png"
	);

	public ShadowEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(ShadowEntity entity) {
		return TEXTURE;
	}
}
