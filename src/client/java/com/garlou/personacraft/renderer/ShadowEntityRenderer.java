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
		float age = entity.tickCount + partialTick;
		if (entity instanceof ShadowBlack) {
			float pulse = 0.04f * (float) Math.sin(age * 0.14f);
			poseStack.scale(1.35f + pulse, 0.72f - pulse * 0.6f, 1.35f + pulse);
		} else if (entity instanceof ShadowBerith) {
			poseStack.scale(1.10f, 1.10f, 1.10f);
		} else if (entity instanceof ShadowAigle) {
			poseStack.translate(0.0, 0.08 + 0.06 * Math.sin(age * 0.16), 0.0);
			poseStack.scale(0.95f, 1.0f, 0.95f);
		}
	}

	@Override
	public ResourceLocation getTextureLocation(ShadowEntity entity) {
		return TEXTURE;
	}
}
