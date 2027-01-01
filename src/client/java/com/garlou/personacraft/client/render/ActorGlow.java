package com.garlou.personacraft.client.render;

import com.garlou.personacraft.client.model.ActorModel;
import com.garlou.personacraft.client.model.GeoModels;
import com.garlou.personacraft.entity.ShadowMob;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Yeux et braises lumineux dans le noir ; éteints quand l'Ombre chancelle. */
class ActorGlow extends RenderLayer<ShadowMob, ActorModel<ShadowMob>> {
	ActorGlow(RenderLayerParent<ShadowMob, ActorModel<ShadowMob>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, ShadowMob mob, float walk, float walkAmount,
					   float partial, float age, float headYaw, float headPitch) {
		if (!mob.isInvisible() && !mob.isStaggeredPose()) {
			getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GeoModels.glow(mob.persona().id()))),
				0xF000F0, OverlayTexture.NO_OVERLAY);
		}
	}
}
