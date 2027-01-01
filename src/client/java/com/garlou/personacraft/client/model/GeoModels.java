package com.garlou.personacraft.client.model;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.Personas;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Charge geo/&lt;id&gt;.json (produit par tools/gen_assets.py) : ajouter un design ne demande aucun code Java. */
public final class GeoModels {
	private static final Map<String, ActorModel<?>> GUI_CACHE = new HashMap<>();

	private GeoModels() {
	}

	public static ModelLayerLocation layer(String id) {
		return new ModelLayerLocation(PersonaCraft.id(id), "main");
	}

	public static ResourceLocation texture(String id) {
		return PersonaCraft.id("textures/entity/" + id + ".png");
	}

	public static ResourceLocation glow(String id) {
		return PersonaCraft.id("textures/entity/" + id + "_glow.png");
	}

	public static void register() {
		for (Persona persona : Personas.all()) {
			EntityModelLayerRegistry.registerModelLayer(layer(persona.id()), () -> load(persona.id()));
		}
	}

	/** Modèle partagé par les écrans (HUD, menu). */
	public static ActorModel<?> gui(String id) {
		return GUI_CACHE.computeIfAbsent(id, k -> new ActorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(k))));
	}

	private static LayerDefinition load(String id) {
		String path = "/assets/" + PersonaCraft.MOD_ID + "/geo/" + id + ".json";
		try (InputStream in = GeoModels.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("Design 3D absent : " + path);
			}
			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			MeshDefinition mesh = new MeshDefinition();
			Map<String, PartDefinition> parts = new HashMap<>();
			for (JsonElement element : json.getAsJsonArray("parts")) {
				JsonObject part = element.getAsJsonObject();
				CubeListBuilder cubes = CubeListBuilder.create();
				for (JsonElement c : part.getAsJsonArray("cubes")) {
					JsonObject cube = c.getAsJsonObject();
					float[] from = floats(cube, "from");
					float[] size = floats(cube, "size");
					float[] uv = floats(cube, "uv");
					cubes.texOffs((int) uv[0], (int) uv[1]).addBox(from[0], from[1], from[2], size[0], size[1], size[2],
						new CubeDeformation(cube.get("inflate").getAsFloat()));
				}
				float[] pivot = floats(part, "pivot");
				float[] rot = floats(part, "rot");
				PartDefinition parent = part.get("parent").isJsonNull() ? mesh.getRoot() : parts.get(part.get("parent").getAsString());
				String name = part.get("name").getAsString();
				parts.put(name, parent.addOrReplaceChild(name, cubes,
					PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2], rot[0], rot[1], rot[2])));
			}
			int size = json.get("texture_size").getAsInt();
			return LayerDefinition.create(mesh, size, size);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static float[] floats(JsonObject object, String key) {
		JsonArray array = object.getAsJsonArray(key);
		float[] out = new float[array.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = array.get(i).getAsFloat();
		}
		return out;
	}
}
