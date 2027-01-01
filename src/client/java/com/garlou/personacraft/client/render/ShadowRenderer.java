package com.garlou.personacraft.client.render;

import com.garlou.personacraft.client.model.ActorModel;
import com.garlou.personacraft.client.model.GeoModels;
import com.garlou.personacraft.entity.ShadowMob;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShadowRenderer extends MobRenderer<ShadowMob, ActorModel<ShadowMob>> {
	private final ResourceLocation texture;

	public ShadowRenderer(EntityRendererProvider.Context context, String id) {
		super(context, new ActorModel<>(context.bakeLayer(GeoModels.layer(id))), 0.5f);
		texture = GeoModels.texture(id);
		addLayer(new ActorGlow(this));
	}

	@Override
	protected void setupRotations(ShadowMob mob, PoseStack pose, float age, float bodyYaw, float partial, float scale) {
		super.setupRotations(mob, pose, age, bodyYaw, partial, scale);
		if (mob.isStaggeredPose()) {
			pose.translate(0, 0.25, 0);
			pose.mulPose(Axis.XP.rotationDegrees(62));
		} else if (mob.floats() && mob.deathTime == 0) {
			pose.translate(0, 0.15 + Mth.sin(age * 0.09f) * 0.1, 0);
		}
	}

	@Override
	protected void scale(ShadowMob mob, PoseStack pose, float partial) {
		if (mob.isBoss()) {
			pose.scale(1.65f, 1.65f, 1.65f);
		}
	}

	@Override
	public ResourceLocation getTextureLocation(ShadowMob mob) {
		return texture;
	}
}
