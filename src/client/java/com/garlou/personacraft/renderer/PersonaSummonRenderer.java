package com.garlou.personacraft.renderer;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.entity.ShadowAigle;
import com.garlou.personacraft.entity.ShadowBerith;
import com.garlou.personacraft.entity.ShadowBlack;
import com.garlou.personacraft.entity.ShadowEntity;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.ui.PersonaHudOverlay;
import com.garlou.personacraft.ui.PersonaTargetOverlay;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Lane A (PC1 - UI & Client) Persona summon aura & burst visual effects.
 */
public final class PersonaSummonRenderer {
	private static int tickCounter = 0;
	private static boolean wasSummoned = false;

	private PersonaSummonRenderer() {
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.isPaused()) {
			return;
		}

		tickCounter++;
		if (tickCounter % 5 == 0) {
			tickShadowAuras(client, player);
		}

		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		boolean isSummoned = snapshot.summoned();
		if (isSummoned && !wasSummoned) {
			triggerSummonBurst(client, player);
		}
		wasSummoned = isSummoned;

		if (!isSummoned) {
			return;
		}

		if (tickCounter % 3 != 0) {
			return;
		}

		double angle = (tickCounter * 0.25) % (Math.PI * 2.0);
		double radius = 0.85;
		double px = player.getX() + Math.cos(angle) * radius;
		double pz = player.getZ() + Math.sin(angle) * radius;
		double py = player.getY() + 0.9 + Math.sin(tickCounter * 0.15) * 0.35;

		// Double-helix Velvet aura
		client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 0.0, 0.02, 0.0);
		double oppAngle = angle + Math.PI;
		client.level.addParticle(
			ParticleTypes.END_ROD,
			player.getX() + Math.cos(oppAngle) * radius,
			player.getY() + 0.9 - Math.sin(tickCounter * 0.15) * 0.35,
			player.getZ() + Math.sin(oppAngle) * radius,
			0.0,
			0.01,
			0.0
		);

		if (tickCounter % 6 == 0) {
			client.level.addParticle(
				ParticleTypes.ENCHANT,
				player.getX(),
				player.getY() + 1.4,
				player.getZ(),
				(Math.random() - 0.5) * 0.4,
				0.25,
				(Math.random() - 0.5) * 0.4
			);
			if (snapshot.oneMoreTicks() > 0) {
				client.level.addParticle(
					ParticleTypes.ELECTRIC_SPARK,
					player.getX() + (Math.random() - 0.5) * 0.9,
					player.getY() + 0.3 + Math.random() * 1.4,
					player.getZ() + (Math.random() - 0.5) * 0.9,
					0.0,
					0.15,
					0.0
				);
			}
		}
	}

	private static void triggerSummonBurst(Minecraft client, LocalPlayer player) {
		for (int i = 0; i < 16; i++) {
			double angle = (Math.PI * 2.0 * i) / 16.0;
			double vx = Math.cos(angle) * 0.18;
			double vz = Math.sin(angle) * 0.18;
			client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), vx, 0.08, vz);
			client.level.addParticle(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), vx * 0.6, 0.12, vz * 0.6);
		}
	}

	public static void triggerSkillFx(Minecraft client, Element element) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			return;
		}
		ParticleOptions particle = switch (element) {
			case FIRE -> ParticleTypes.FLAME;
			case ICE -> ParticleTypes.SNOWFLAKE;
			case ELECTRIC -> ParticleTypes.ELECTRIC_SPARK;
			case WIND -> ParticleTypes.CLOUD;
			case PSYCHIC -> ParticleTypes.PORTAL;
			case NUCLEAR -> ParticleTypes.GLOW;
			case BLESS -> ParticleTypes.END_ROD;
			case CURSE -> ParticleTypes.WITCH;
			case ALMIGHTY -> ParticleTypes.SONIC_BOOM;
			case SUPPORT -> ParticleTypes.HAPPY_VILLAGER;
			case PHYSICAL, GUN -> ParticleTypes.CRIT;
		};

		Vec3 look = player.getLookAngle();
		Vec3 origin = player.getEyePosition().add(look.scale(1.2));
		for (int i = 0; i < 12; i++) {
			double spreadX = (Math.random() - 0.5) * 0.6;
			double spreadY = (Math.random() - 0.5) * 0.4;
			double spreadZ = (Math.random() - 0.5) * 0.6;
			client.level.addParticle(
				particle,
				origin.x + spreadX,
				origin.y + spreadY,
				origin.z + spreadZ,
				look.x * 0.25,
				look.y * 0.25,
				look.z * 0.25
			);
		}
	}

	public static void renderWorldHalo(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		HudSnapshot snapshot = PersonaHudOverlay.getSnapshot();
		if (player == null || !snapshot.summoned()) {
			return;
		}

		PoseStack poseStack = context.matrixStack();
		if (poseStack == null) {
			return;
		}

		Vec3 cam = context.camera().getPosition();
		float time = (System.currentTimeMillis() % 10000L) / 1000.0f;
		int segments = 24;
		Tesselator tesselator = Tesselator.getInstance();

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);

		// Target Lock-On Ring (visible in both 1st and 3rd person, color-coded by affinity)
		LivingEntity target = PersonaTargetOverlay.findTarget(mc);
		if (target != null) {
			int tRgb = PersonaTargetOverlay.affinityRgb(target, snapshot);
			int tr = (tRgb >> 16) & 0xFF;
			int tg = (tRgb >> 8) & 0xFF;
			int tb = tRgb & 0xFF;
			poseStack.pushPose();
			poseStack.translate(target.getX() - cam.x, target.getY() + 0.05 - cam.y, target.getZ() - cam.z);
			Matrix4f tMat = poseStack.last().pose();
			boolean isPriorityTarget = (tRgb == 0xFFFACC15 || tRgb == 0xFF22D3EE);
			float tRadius = Math.max(0.65f, target.getBbWidth() * 0.85f) + (isPriorityTarget ? 0.07f * (float) Math.sin(time * 6.0) : 0.0f);
			BufferBuilder tBuf = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
			for (int i = 0; i <= segments; i++) {
				double a = (Math.PI * 2.0 * i / segments) + time * 2.2;
				tBuf.addVertex(tMat, (float) Math.cos(a) * tRadius, 0.0f, (float) Math.sin(a) * tRadius)
					.setColor(tr, tg, tb, 225);
			}
			BufferUploader.drawWithShader(tBuf.buildOrThrow());

			if (tRgb == 0xFFFACC15 || tRgb == 0xFF22D3EE) {
				float innerRadius = tRadius * 0.62f;
				BufferBuilder innerBuf = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
				for (int i = 0; i <= segments; i++) {
					double a = (Math.PI * 2.0 * i / segments) - time * 3.0;
					innerBuf.addVertex(tMat, (float) Math.cos(a) * innerRadius, 0.04f, (float) Math.sin(a) * innerRadius)
						.setColor(tr, tg, tb, 210);
				}
				BufferUploader.drawWithShader(innerBuf.buildOrThrow());
			}
			poseStack.popPose();
		}

		if (mc.options.getCameraType().isFirstPerson()) {
			RenderSystem.enableCull();
			RenderSystem.disableBlend();
			return;
		}

		int rgb = 0xFF3A86FF;
		if (snapshot.oneMoreTicks() > 0) {
			rgb = 0xFFFACC15;
		} else if (snapshot.activePersona() != null && !snapshot.activePersona().skills().isEmpty()) {
			int idx = Math.clamp(snapshot.selectedSkillIndex(), 0, snapshot.activePersona().skills().size() - 1);
			rgb = PersonaHudOverlay.elementColor(snapshot.activePersona().skills().get(idx).element());
		}
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;

		double px = player.getX() - cam.x;
		double py = player.getY() + player.getBbHeight() + 0.45 - cam.y;
		double pz = player.getZ() - cam.z;

		poseStack.pushPose();
		poseStack.translate(px, py, pz);

		Matrix4f matrix = poseStack.last().pose();
		float radius = snapshot.oneMoreTicks() > 0 ? 0.78f : 0.65f;

		BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i <= segments; i++) {
			double a = (Math.PI * 2.0 * i / segments) + time * 1.6;
			float x = (float) Math.cos(a) * radius;
			float z = (float) Math.sin(a) * radius;
			float y = (float) Math.sin(a * 2.0 + time * 3.0) * 0.04f;
			buffer.addVertex(matrix, x, y, z).setColor(r, g, b, 220);
		}
		BufferUploader.drawWithShader(buffer.buildOrThrow());

		// Counter-rotating Ground Velvet Star Seal beneath player's feet
		float groundY = (float) (player.getY() + 0.04 - cam.y - py);
		float sealRadius = snapshot.oneMoreTicks() > 0 ? 1.35f : 1.15f;
		BufferBuilder sealRing = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i <= segments; i++) {
			double a = (Math.PI * 2.0 * i / segments) - time * 0.9;
			sealRing.addVertex(matrix, (float) Math.cos(a) * sealRadius, groundY, (float) Math.sin(a) * sealRadius)
				.setColor(r, g, b, 150);
		}
		BufferUploader.drawWithShader(sealRing.buildOrThrow());

		BufferBuilder star = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i <= 5; i++) {
			int vertexIndex = (i * 2) % 5;
			double a = (Math.PI * 2.0 * vertexIndex / 5.0) - time * (snapshot.oneMoreTicks() > 0 ? 2.2 : 0.9);
			star.addVertex(matrix, (float) Math.cos(a) * sealRadius, groundY + 0.01f, (float) Math.sin(a) * sealRadius)
				.setColor(r, g, b, 180);
		}
		BufferUploader.drawWithShader(star.buildOrThrow());

		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		poseStack.popPose();
	}

	public static void triggerAllOutBurst(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			return;
		}
		for (int i = 0; i < 24; i++) {
			double angle = (Math.PI * 2.0 * i) / 24.0;
			double vx = Math.cos(angle) * 0.45;
			double vz = Math.sin(angle) * 0.45;
			client.level.addParticle(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), vx, 0.15, vz);
			client.level.addParticle(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8, player.getZ(), vx * 0.7, 0.08, vz * 0.7);
		}
	}

	public static void triggerLevelUpBurst(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			return;
		}
		for (int i = 0; i < 20; i++) {
			double angle = (Math.PI * 2.0 * i) / 20.0;
			double vx = Math.cos(angle) * 0.22;
			double vz = Math.sin(angle) * 0.22;
			client.level.addParticle(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), vx, 0.22, vz);
			client.level.addParticle(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), vx * 0.8, 0.18, vz * 0.8);
		}
	}

	public static void triggerOneMoreBurst(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			return;
		}
		for (int i = 0; i < 14; i++) {
			double angle = (Math.PI * 2.0 * i) / 14.0;
			client.level.addParticle(
				ParticleTypes.ELECTRIC_SPARK,
				player.getX() + Math.cos(angle) * 0.8,
				player.getY() + 1.1,
				player.getZ() + Math.sin(angle) * 0.8,
				0.0,
				0.12,
				0.0
			);
		}
	}

	private static void tickShadowAuras(Minecraft client, LocalPlayer player) {
		AABB area = player.getBoundingBox().inflate(18.0);
		for (LivingEntity entity : client.level.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && (e instanceof ShadowEntity || e.hasCustomName()))) {
			String name = entity.hasCustomName() ? entity.getCustomName().getString() : "";
			if (name.contains("Reaper")) {
				client.level.addParticle(
					ParticleTypes.SOUL_FIRE_FLAME,
					entity.getX() + (Math.random() - 0.5) * 0.9,
					entity.getY() + 0.6 + Math.random() * 1.4,
					entity.getZ() + (Math.random() - 0.5) * 0.9,
					0.0,
					0.04,
					0.0
				);
				client.level.addParticle(
					ParticleTypes.CRIMSON_SPORE,
					entity.getX() + (Math.random() - 0.5) * 1.1,
					entity.getY() + 1.0 + Math.random(),
					entity.getZ() + (Math.random() - 0.5) * 1.1,
					0.0,
					0.02,
					0.0
				);
			} else if (entity instanceof ShadowEntity || name.contains("Shadow")) {
				ParticleOptions subtypeParticle = ParticleTypes.WITCH;
				if (entity instanceof ShadowBerith) {
					subtypeParticle = ParticleTypes.FLAME;
				} else if (entity instanceof ShadowAigle) {
					subtypeParticle = ParticleTypes.END_ROD;
				} else if (entity instanceof ShadowBlack) {
					subtypeParticle = ParticleTypes.PORTAL;
				}
				client.level.addParticle(
					subtypeParticle,
					entity.getX() + (Math.random() - 0.5) * 0.7,
					entity.getY() + 0.5 + Math.random() * 1.2,
					entity.getZ() + (Math.random() - 0.5) * 0.7,
					0.0,
					0.03,
					0.0
				);
			}
		}
	}
}
