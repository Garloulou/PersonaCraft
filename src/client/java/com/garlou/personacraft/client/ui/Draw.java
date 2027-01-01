package com.garlou.personacraft.client.ui;

import com.garlou.personacraft.client.model.ActorModel;
import com.garlou.personacraft.client.model.GeoModels;
import com.garlou.personacraft.persona.Element;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

/** Charte graphique « théâtre masqué » : prune, laiton, ivoire. Toutes les couleurs et formes de l'UI passent par ici. */
public final class Draw {
	public static final int PLUM = 0xF01B1430;
	public static final int PLUM_LIGHT = 0xFF33264F;
	public static final int BRASS = 0xFFE8B04A;
	public static final int BRASS_DARK = 0xFF8A6428;
	public static final int IVORY = 0xFFF4EBDD;
	public static final int MUTED = 0xFF9A8FB0;
	public static final int TEAL = 0xFF66F0D8;

	private Draw() {
	}

	/** Quadrilatère quelconque ; points dans l'ordre haut-gauche, bas-gauche, bas-droite, haut-droite. */
	public static void quad(GuiGraphics g, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int color) {
		Matrix4f m = g.pose().last().pose();
		VertexConsumer v = g.bufferSource().getBuffer(RenderType.gui());
		v.addVertex(m, x1, y1, 0).setColor(color);
		v.addVertex(m, x2, y2, 0).setColor(color);
		v.addVertex(m, x3, y3, 0).setColor(color);
		v.addVertex(m, x4, y4, 0).setColor(color);
	}

	/** Cartouche aux coins coupés avec liseré de laiton. */
	public static void plaque(GuiGraphics g, float x, float y, float w, float h, int fill, int border) {
		octagon(g, x - 1, y - 1, w + 2, h + 2, border);
		octagon(g, x, y, w, h, fill | 0xFF000000);
	}

	private static void octagon(GuiGraphics g, float x, float y, float w, float h, int color) {
		float c = Math.min(5, h / 3);
		quad(g, x + c, y, x, y + c, x + w, y + c, x + w - c, y, color);
		quad(g, x, y + c, x, y + h - c, x + w, y + h - c, x + w, y + c, color);
		quad(g, x, y + h - c, x + c, y + h, x + w - c, y + h, x + w, y + h - c, color);
	}

	public static void bar(GuiGraphics g, float x, float y, float w, float h, float ratio, int color) {
		quad(g, x, y, x, y + h, x + w, y + h, x + w, y, 0xFF0E0A1A);
		float f = w * Math.clamp(ratio, 0, 1);
		if (f > 0) {
			quad(g, x, y, x, y + h, x + f, y + h, x + f, y, color);
			quad(g, x, y, x, y + 1, x + f, y + 1, x + f, y, 0x60FFFFFF);
		}
	}

	/** Losange de couleur : l'élément d'un skill. */
	public static void gem(GuiGraphics g, float cx, float cy, float r, Element element) {
		quad(g, cx, cy - r - 1, cx - r - 1, cy, cx, cy + r + 1, cx + r + 1, cy, 0xFF0E0A1A);
		quad(g, cx, cy - r, cx - r, cy, cx, cy + r, cx + r, cy, element.color);
		quad(g, cx, cy - r, cx - r, cy, cx, cy, cx, cy, 0x70FFFFFF);
	}

	public static void centered(GuiGraphics g, Component text, float cx, float y, int color, float scale) {
		Font font = Minecraft.getInstance().font;
		g.pose().pushPose();
		g.pose().translate(cx, y, 0);
		g.pose().scale(scale, scale, 1);
		g.drawString(font, text, -font.width(text) / 2, 0, color, true);
		g.pose().popPose();
	}

	/** Modèle 3D dans l'interface ; (x, y) = position des pieds. */
	public static void actor(GuiGraphics g, String id, float x, float y, float size, float yaw, float cast, boolean silhouette) {
		Minecraft mc = Minecraft.getInstance();
		float age = (System.currentTimeMillis() % 1_000_000L) / 50f;
		ActorModel<?> model = GeoModels.gui(id);
		model.animate(age, 0, 0, 0, 0, cast, false);
		g.flush();
		PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate(x, y, 150);
		pose.scale(size, size, -size);
		pose.mulPose(Axis.XP.rotationDegrees(-8));
		pose.mulPose(Axis.YP.rotationDegrees(yaw));
		pose.translate(0, -1.501, 0);
		Lighting.setupForEntityInInventory();
		var buffers = mc.renderBuffers().bufferSource();
		model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(GeoModels.texture(id))), 0xF000F0,
			OverlayTexture.NO_OVERLAY, silhouette ? 0xFF120C20 : 0xFFFFFFFF);
		if (!silhouette) {
			model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GeoModels.glow(id))), 0xF000F0, OverlayTexture.NO_OVERLAY);
		}
		buffers.endBatch();
		Lighting.setupFor3DItems();
		pose.popPose();
	}
}
