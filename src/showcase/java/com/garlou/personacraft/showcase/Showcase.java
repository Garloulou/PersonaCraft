package com.garlou.personacraft.showcase;

import com.garlou.personacraft.client.ClientState;
import com.garlou.personacraft.client.Keys;
import com.garlou.personacraft.client.ui.MenuScreen;
import com.garlou.personacraft.client.ui.WheelScreen;
import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.entity.PersonaEntity;
import com.garlou.personacraft.entity.ShadowMob;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.PlayerPersona;
import com.garlou.personacraft.registry.ModEntities;
import com.garlou.personacraft.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** Scénario automatique. Résultats : lignes [SHOWCASE] du journal et run/showcase/screenshots/. */
public class Showcase implements ClientModInitializer {
	private static final Logger LOG = LoggerFactory.getLogger("SHOWCASE");

	private record Step(int delay, Runnable run) {
	}

	private final List<Step> steps = new ArrayList<>();
	private final Minecraft mc = Minecraft.getInstance();
	private int index;
	private int wait;
	private int failures;
	private boolean started;

	@Override
	public void onInitializeClient() {
		switch (System.getProperty("showcase.part", "combat")) {
			case "combat" -> combat();
			case "progress" -> progress();
			default -> throw new IllegalArgumentException("showcase.part inconnu");
		}
		step(20, this::finish);
		Thread watchdog = new Thread(() -> {
			try {
				Thread.sleep(100_000);
			} catch (InterruptedException e) {
				return;
			}
			LOG.error("[SHOWCASE] FAIL délai dépassé, étape {}/{}, écran {}", index, steps.size(), mc.screen);
			Runtime.getRuntime().halt(2);
		}, "showcase-watchdog");
		watchdog.setDaemon(true);
		watchdog.start();
		ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
	}

	private void finish() {
		LOG.info("[SHOWCASE] TERMINE, échecs : {}", failures);
		if (failures > 0) {
			Runtime.getRuntime().halt(1);
		}
		mc.stop();
	}

	private void tick() {
		if (!started) {
			if (mc.screen instanceof AccessibilityOnboardingScreen) {
				mc.setScreen(new TitleScreen()); // premier lancement dans ce dossier
			}
			if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
				started = true;
				createWorld();
			}
			return;
		}
		if (mc.player == null || mc.getSingleplayerServer() == null || index >= steps.size()) {
			return;
		}
		if (++wait >= steps.get(index).delay) {
			wait = 0;
			try {
				steps.get(index).run.run();
			} catch (RuntimeException e) {
				failures++;
				LOG.error("[SHOWCASE] FAIL exception étape {}", index, e);
			}
			index++;
		}
	}

	private void createWorld() {
		mc.options.pauseOnLostFocus = false;
		mc.options.guiScale().set(3);
		mc.getTutorial().setStep(TutorialSteps.NONE);
		mc.options.languageCode = "fr_fr";
		mc.getLanguageManager().setSelected("fr_fr");
		mc.reloadResourcePacks().thenRun(() -> mc.execute(() -> {
			GameRules rules = new GameRules();
			rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
			rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
			rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
			mc.createWorldOpenFlows().createFreshLevel("showcase-" + System.currentTimeMillis(),
				new LevelSettings("Showcase", GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
				new WorldOptions(7, false, false),
				access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), null);
		}));
	}

	// ------------------------------------------------------------------ Outils

	private void step(int delay, Runnable run) {
		steps.add(new Step(delay, run));
	}

	private void check(String name, BooleanSupplier test) {
		step(1, () -> {
			boolean ok = test.getAsBoolean();
			failures += ok ? 0 : 1;
			LOG.info("[SHOWCASE] {} {}", ok ? "PASS" : "FAIL", name);
		});
	}

	private void shot(String name) {
		step(1, () -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
		}));
	}

	private void cmd(String command) {
		step(1, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getCommands().performPrefixedCommand(
			server().createCommandSourceStack().withPermission(4).withSuppressedOutput(), command)));
	}

	private void press(KeyMapping key) {
		step(1, () -> KeyMapping.click(KeyBindingHelper.getBoundKeyOf(key)));
	}

	private void use(Item item) {
		step(2, () -> mc.getSingleplayerServer().execute(() -> server().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item))));
		step(6, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
	}

	private ServerPlayer server() {
		return mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
	}

	private PlayerPersona state() {
		return PersonaService.state(server());
	}

	private List<ShadowMob> shadows() {
		return server().serverLevel().getEntitiesOfClass(ShadowMob.class, server().getBoundingBox().inflate(40), ShadowMob::isAlive);
	}

	private boolean dropped(Item item) {
		AABB area = server().getBoundingBox().inflate(40);
		return server().getInventory().contains(new ItemStack(item))
			|| !server().serverLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(item)).isEmpty();
	}

	private boolean allShadows(Predicate<ShadowMob> test) {
		return !shadows().isEmpty() && shadows().stream().allMatch(test);
	}

	private void clean() {
		cmd("kill @e[type=!player]");
		cmd("effect clear @s");
		cmd("effect give @s minecraft:instant_health 1 5");
		cmd("tp @s 0 -60 0 0 0");
	}

	// ------------------------------------------------------------------ Scénario

	/** Éveil, designs, faiblesse, Encore, Grand Final. */
	private void combat() {
		step(60, () -> mc.options.hideGui = false);
		cmd("time set 1000");
		cmd("tp @s 0 -60 0 0 0");
		check("aucun double au départ", () -> !state().awakened() && !ClientState.awakened());
		press(Keys.CAST);
		shot("01_avant_eveil");
		step(5, () -> {
		});
		press(Keys.MENU);
		step(5, () -> {
		});
		shot("02_guide");
		step(1, () -> mc.setScreen(null));

		use(ModItems.BLANK_MASK);
		step(14, () -> {
		});
		shot("03_eveil");
		step(10, () -> {
		});
		check("Vesper éveillé, masque consommé", () -> state().active.equals("vesper") && server().getMainHandItem().isEmpty());
		check("double 3D présent dans le monde", () -> !server().serverLevel().getEntitiesOfClass(PersonaEntity.class,
			server().getBoundingBox().inflate(6)).isEmpty());

		// Galerie des designs, de jour
		step(40, () -> {
		});
		clean();
		cmd("summon personacraft:rimeling -2.6 -60 5 {NoAI:1b,Rotation:[180f,0f]}");
		cmd("summon personacraft:cinderbell 0 -60 5 {NoAI:1b,Rotation:[180f,0f]}");
		cmd("summon personacraft:slagling 3.2 -60 6 {NoAI:1b,Rotation:[180f,0f]}");
		step(1, () -> mc.options.hideGui = true);
		step(25, () -> {
		});
		shot("04_designs_face");
		cmd("tp @s 5 -59 1.5 50 8");
		step(10, () -> {
		});
		shot("05_designs_cote");
		cmd("time set 18000");
		step(15, () -> {
		});
		shot("06_designs_nuit");
		step(1, () -> mc.options.hideGui = false);
		cmd("time set 1000");

		// Faiblesse -> chancelant -> Encore -> Grand Final -> masque
		clean();
		cmd("summon personacraft:rimeling 0 -60 6");
		step(3, () -> ClientState.send(Net.Action.Kind.SELECT, "1"));
		step(8, () -> {
		});
		shot("07_viseur_faible");
		press(Keys.CAST);
		step(9, () -> {
		});
		shot("08_attaque");
		step(8, () -> {
		});
		check("la faiblesse fait chanceler", () -> allShadows(CombatEngine::isStaggered));
		check("Encore accordé", () -> state().encoreEnd > PersonaService.now(server()));
		check("Focus dépensé", () -> state().focus < state().maxFocus());
		check("cible chancelante immobile", () -> allShadows(ShadowMob::isStaggeredPose));
		step(6, () -> {
		});
		check("Grand Final proposé au client", () -> ClientState.get().finale());
		shot("09_chancelant");
		press(Keys.FINALE);
		step(9, () -> {
		});
		check("pas de second Grand Final pendant le premier", () -> !CombatEngine.finaleReady(server()) && !ClientState.get().finale());
		shot("10_grand_final");
		step(20, () -> {
		});
		check("Ombre vaincue", () -> shadows().isEmpty());
		check("masque garanti par le Grand Final", () -> dropped(ModItems.mask("rimeling")));
		check("XP gagnée", () -> state().progress().xp > 0 || state().progress().level > 1);

		// Brûlure mortelle : doit quand même rapporter de l'XP
		clean();
		cmd("summon minecraft:zombie 0 -60 5 {NoAI:1b,Health:13f,IsBaby:0b}");
		int[] before = new int[1];
		step(5, () -> before[0] = state().progress().level * 1000 + state().progress().xp);
		step(30, () -> {
		});
		press(Keys.CAST);
		step(70, () -> {
		});
		check("un mob vanilla tué au skill ou par sa brûlure rapporte de l'XP",
			() -> state().progress().level * 1000 + state().progress().xp > before[0]);

	}

	/** Collection, interface, fusion, attaque des Ombres, Bal. */
	private void progress() {
		step(40, () -> mc.options.hideGui = false);
		cmd("time set 1000");
		cmd("tp @s 0 -60 0 0 0");
		use(ModItems.BLANK_MASK);
		step(50, () -> {
		});
		use(ModItems.mask("rimeling"));
		step(12, () -> {
		});
		check("Givrelin appris, Vesper toujours porté", () -> state().owned.containsKey("rimeling") && state().active.equals("vesper"));
		int[] level = new int[1];
		step(1, () -> level[0] = state().progress().level);
		step(2, () -> ClientState.send(Net.Action.Kind.EQUIP, "rimeling"));
		step(4, () -> ClientState.send(Net.Action.Kind.EQUIP, "vesper"));
		step(6, () -> {
		});
		check("changer de double conserve le niveau", () -> state().active.equals("vesper") && state().progress().level == level[0]);
		step(2, () -> ClientState.send(Net.Action.Kind.EQUIP, "slagling"));
		step(4, () -> {
		});
		check("impossible de porter un double non obtenu", () -> state().active.equals("vesper"));
		step(2, () -> ClientState.send(Net.Action.Kind.FUSE, "slagling"));
		step(4, () -> {
		});
		check("fusion refusée sans les conditions", () -> !state().owned.containsKey("slagling"));
		step(60, () -> KeyMapping.set(KeyBindingHelper.getBoundKeyOf(Keys.WHEEL), false));
		step(1, () -> mc.setScreen(new WheelScreen() {
			@Override
			public void tick() {
			}
		}));
		step(4, () -> {
		});
		shot("11_roue");
		step(1, () -> mc.setScreen(null));
		press(Keys.MENU);
		step(4, () -> {
		});
		shot("12_menu_masques");
		step(1, () -> mc.setScreen(null));

		// Fusion
		cmd("persona unlock cinderbell");
		step(3, () -> ClientState.send(Net.Action.Kind.EQUIP, "rimeling"));
		step(4, () -> {
		});
		cmd("persona level 5");
		step(3, () -> ClientState.send(Net.Action.Kind.EQUIP, "cinderbell"));
		step(4, () -> {
		});
		cmd("persona level 5");
		cmd("experience add @s 10 levels");
		use(ModItems.LOGE_KEY);
		step(8, () -> {
		});
		check("la Clé ouvre la Loge", () -> mc.screen instanceof MenuScreen);
		shot("13_loge");
		step(1, () -> ClientState.send(Net.Action.Kind.FUSE, "slagling"));
		step(6, () -> {
		});
		check("fusion réussie, 8 niveaux payés", () -> state().owned.containsKey("slagling") && server().experienceLevel == 2);
		step(1, () -> mc.setScreen(null));

		check("sauvegarde relue à l'identique", () -> PlayerPersona.load(state().save()).save().equals(state().save()));
		check("les Ombres apparaissent naturellement", () -> server().serverLevel().getBiome(server().blockPosition()).value()
			.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream().filter(e -> e.type == ModEntities.RIMELING
				|| e.type == ModEntities.CINDERBELL).count() == 2);

		// Double à la troisième personne
		step(50, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		step(2, () -> ClientState.send(Net.Action.Kind.EQUIP, "vesper"));
		step(15, () -> {
		});
		shot("14_double_3e_personne");
		step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

		// Attaque annoncée d'une Ombre
		clean();
		cmd("summon personacraft:cinderbell 0 -60 9");
		float[] health = new float[1];
		step(5, () -> health[0] = server().getHealth());
		step(12, () -> {
		});
		shot("15_attaque_annoncee");
		step(70, () -> {
		});
		check("une Ombre blesse le joueur immobile", () -> server().getHealth() < health[0]);

		// Bal complet
		clean();
		cmd("effect give @s minecraft:resistance 600 4 true");
		use(ModItems.INVITATION);
		step(40, () -> {
		});
		check("acte 1 : deux Ombres", () -> shadows().size() == 2);
		shot("16_bal_acte1");
		cmd("kill @e[type=personacraft:rimeling]");
		step(85, () -> {
		});
		check("acte 2 : trois Ombres, même tuées hors combat", () -> shadows().size() == 3);
		cmd("kill @e[type=!player,type=!item]");
		step(85, () -> {
		});
		check("acte 3 : le Scoriélin", () -> shadows().size() == 1 && shadows().getFirst().isBoss());
		shot("17_bal_boss");
		cmd("kill @e[type=personacraft:slagling]");
		step(85, () -> {
		});
		check("trésor du Bal reçu", () -> dropped(net.minecraft.world.item.Items.DIAMOND));
		shot("18_bal_victoire");
	}
}
