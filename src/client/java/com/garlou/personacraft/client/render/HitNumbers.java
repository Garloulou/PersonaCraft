package com.garlou.personacraft.client.render;

import com.garlou.personacraft.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Chiffres de dégâts et mentions (FAIBLE, CRITIQUE…) qui montent au-dessus des cibles. */
public final class HitNumbers {
	private static final int LIFE = 28;

	private static final class Number {
		final Vec3 pos;
		final Net.Hit hit;
		int age;

		Number(Vec3 pos, Net.Hit hit) {
			this.pos = pos;
			this.hit = hit;
		}
	}

	private static final List<Number> NUMBERS = new ArrayList<>();

	private HitNumbers() {
	}

	public static void add(Net.Hit hit) {
		Minecraft mc = Minecraft.getInstance();
		Entity entity = mc.level == null ? null : mc.level.getEntity(hit.entity());
		if (entity != null && entity != mc.player) {
			NUMBERS.add(new Number(entity.position().add(0, entity.getBbHeight() + 0.35, 0), hit));
		}
	}

	public static void tick() {
		NUMBERS.removeIf(n -> ++n.age > LIFE);
	}

	public static void clear() {
		NUMBERS.clear();
	}

	public static void render(WorldRenderContext context) {
		if (NUMBERS.isEmpty() || context.consumers() == null || context.matrixStack() == null) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		PoseStack pose = context.matrixStack();
		Vec3 camera = context.camera().getPosition();
		for (Number n : NUMBERS) {
			float t = (n.age + context.tickCounter().getGameTimeDeltaPartialTick(false)) / LIFE;
			float pop = t < 0.15f ? 0.6f + t / 0.15f * 0.6f : 1.2f - Math.min(0.2f, (t - 0.15f));
			int alpha = Math.clamp((int) ((1 - Math.max(0, t - 0.6f) / 0.4f) * 255), 8, 255) << 24;
			pose.pushPose();
			pose.translate(n.pos.x - camera.x, n.pos.y - camera.y + t * 0.7, n.pos.z - camera.z);
			pose.mulPose(context.camera().rotation());
			float scale = 0.032f * pop;
			pose.scale(scale, -scale, scale);
			String amount = switch (n.hit.kind()) {
				case BLOCK -> "";
				case HEAL -> "+" + Math.round(n.hit.amount());
				default -> String.valueOf(Math.round(n.hit.amount()));
			};
			draw(font, context, pose, Component.literal(amount), 0, n.hit.color() & 0xFFFFFF | alpha);
			if (n.hit.kind() != Net.Hit.Kind.NORMAL && n.hit.kind() != Net.Hit.Kind.HEAL) {
				pose.scale(0.7f, 0.7f, 0.7f);
				draw(font, context, pose, Component.translatable("hit.personacraft." + n.hit.kind().name().toLowerCase()),
					-13, 0xF4EBDD | alpha);
			}
			pose.popPose();
		}
	}

	private static void draw(Font font, WorldRenderContext context, PoseStack pose, Component text, int y, int color) {
		font.drawInBatch(text, -font.width(text) / 2f, y, color, false, pose.last().pose(), context.consumers(),
			Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
	}
}
