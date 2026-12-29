package com.garlou.personacraft.renderer;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.entity.ShadowAigle;
import com.garlou.personacraft.entity.ShadowBerith;
import com.garlou.personacraft.entity.ShadowBlack;
import com.garlou.personacraft.entity.ShadowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Lane A (PC1 - UI & Client) renderer for custom Shadow entities with subtype proportions and glowing eyes.
 */
public class ShadowEntityRenderer extends HumanoidMobRenderer<ShadowEntity, HumanoidModel<ShadowEntity>> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
		PersonaCraft.MOD_ID,
		"textures/entity/shadow_entity.png"
	);
	private static final RenderType EYES_TYPE = RenderType.eyes(
		ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, "textures/entity/shadow_entity_eyes.png")
	);

	public ShadowEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return EYES_TYPE;
			}
		});
	}

	@Override
	protected void scale(ShadowEntity entity, PoseStack poseStack, float partialTick) {
		if (entity instanceof ShadowBlack) {
			poseStack.scale(1.35f, 0.72f, 1.35f);
		} else if (entity instanceof ShadowBerith) {
			poseStack.scale(1.08f, 1.08f, 1.08f);
		} else if (entity instanceof ShadowAigle) {
			poseStack.scale(0.95f, 1.0f, 0.95f);
		}
	}

	@Override
	public ResourceLocation getTextureLocation(ShadowEntity entity) {
		return TEXTURE;
	}
}
