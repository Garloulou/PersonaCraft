package com.garlou.personacraft.client.model;

import com.garlou.personacraft.entity.PersonaActor;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Animations communes à tous les designs, appliquées selon le nom des pièces. Une pièce absente est ignorée. */
public class ActorModel<T extends Entity> extends HierarchicalModel<T> {
	private static final ModelPart NONE = new ModelPart(java.util.List.of(), java.util.Map.of());

	private final ModelPart root;
	private final ModelPart head, body, armR, armL, legR, legL, halo, crest, tail, core;

	public ActorModel(ModelPart root) {
		super(RenderType::entityCutoutNoCull);
		this.root = root;
		head = find("head");
		body = find("body");
		armR = find("arm_r");
		armL = find("arm_l");
		legR = find("leg_r");
		legL = find("leg_l");
		halo = find("halo");
		crest = find("crest");
		tail = find("tail");
		core = find("core");
	}

	private ModelPart find(String name) {
		return getAnyDescendantWithName(name).orElse(NONE);
	}

	@Override
	public ModelPart root() {
		return root;
	}

	@Override
	public void setupAnim(T entity, float walk, float walkAmount, float age, float headYaw, float headPitch) {
		float partial = age - entity.tickCount;
		float cast = entity instanceof PersonaActor actor ? actor.castProgress(partial) : 0;
		boolean staggered = entity instanceof PersonaActor actor && actor.isStaggeredPose();
		animate(age, walk, walkAmount, headYaw, headPitch, cast, staggered);
	}

	public void animate(float age, float walk, float walkAmount, float headYaw, float headPitch, float cast, boolean staggered) {
		root.getAllParts().forEach(ModelPart::resetPose);
		if (staggered) {
			armR.zRot += 0.9f;
			armL.zRot -= 0.9f;
			head.zRot += Mth.sin(age * 0.35f) * 0.18f;
			head.xRot += 0.25f;
			return;
		}
		float breath = Mth.sin(age * 0.09f);
		head.yRot += headYaw * Mth.DEG_TO_RAD * 0.8f;
		head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8f;
		body.zRot += Mth.cos(walk * 0.66f) * 0.1f * walkAmount;
		legR.xRot += Mth.cos(walk * 0.66f) * 1.1f * walkAmount;
		legL.xRot -= Mth.cos(walk * 0.66f) * 1.1f * walkAmount;
		armR.xRot -= Mth.cos(walk * 0.66f) * 0.8f * walkAmount;
		armL.xRot += Mth.cos(walk * 0.66f) * 0.8f * walkAmount;
		armR.zRot += 0.07f + breath * 0.05f;
		armL.zRot -= 0.07f + breath * 0.05f;
		halo.zRot += age * 0.02f;
		crest.xRot += breath * 0.05f;
		tail.xRot += 0.12f + breath * 0.06f + walkAmount * 0.4f;
		core.y += breath * 0.5f;
		if (cast > 0) {
			// Élan vers l'arrière puis geste sec vers l'avant.
			float swing = cast < 0.35f ? Mth.lerp(cast / 0.35f, 0, 1) : Mth.lerp((cast - 0.35f) / 0.65f, -1.6f, 0);
			armR.xRot += swing * 1.1f;
			armR.zRot += Math.abs(swing) * 0.25f;
			body.xRot -= swing * 0.12f;
			head.xRot -= swing * 0.1f;
			halo.zRot += cast * Mth.TWO_PI;
		}
	}
}
