package com.garlou.personacraft.client.render;

import com.garlou.personacraft.client.model.ActorModel;
import com.garlou.personacraft.client.model.GeoModels;
import com.garlou.personacraft.entity.PersonaEntity;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Personas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Affiche le double invoqué près de son propriétaire, avec une apparition progressive. */
public class PersonaRenderer extends EntityRenderer<PersonaEntity> {
	private final Map<String, ActorModel<PersonaEntity>> models = new HashMap<>();

	public PersonaRenderer(EntityRendererProvider.Context context) {
		super(context);
		for (Persona persona : Personas.all()) {
			models.put(persona.id(), new ActorModel<>(context.bakeLayer(GeoModels.layer(persona.id()))));
		}
	}

	@Override
	public void render(PersonaEntity actor, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		ActorModel<PersonaEntity> model = models.get(actor.personaId());
		if (model == null) {
			return;
		}
		float age = actor.tickCount + partial;
		float grow = Mth.clamp(age / 6f, 0.05f, 1);
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, actor.yRotO, actor.getYRot())));
		pose.scale(-grow, -grow, grow);
		pose.translate(0, -1.501, 0);
		model.setupAnim(actor, 0, 0, age, 0, 0);
		int lit = Math.max(light, 0x800080); // toujours lisible, même la nuit
		model.renderToBuffer(pose, buffers.getBuffer(model.renderType(getTextureLocation(actor))), lit, OverlayTexture.NO_OVERLAY);
		model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GeoModels.glow(actor.personaId()))), 0xF000F0, OverlayTexture.NO_OVERLAY);
		pose.popPose();
		super.render(actor, yaw, partial, pose, buffers, light);
	}

	@Override
	public ResourceLocation getTextureLocation(PersonaEntity actor) {
		return GeoModels.texture(actor.personaId());
	}
}
