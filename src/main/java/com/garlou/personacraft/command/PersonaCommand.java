package com.garlou.personacraft.command;

import com.garlou.personacraft.combat.CombatEngine;
import com.garlou.personacraft.combat.ShadowEncounterManager;
import com.garlou.personacraft.combat.VelvetChallengeManager;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaEvolutionRegistry;
import com.garlou.personacraft.persona.PersonaFusionRegistry;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PersonaRegistry;
import com.garlou.personacraft.persona.PlayerPersonaState;
import com.garlou.personacraft.persona.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Lane B (PC2 - Core & Gameplay) /persona command registration.
 */
public final class PersonaCommand {
	private static final SuggestionProvider<CommandSourceStack> PERSONA_SUGGESTIONS = (ctx, builder) ->
		SharedSuggestionProvider.suggest(
			PersonaRegistry.all().stream().map(Persona::id),
			builder
		);

	private PersonaCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			registerCommands(dispatcher)
		);
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("persona")
			.then(Commands.literal("list")
				.executes(ctx -> listPersonas(ctx.getSource())))
			.then(Commands.literal("status")
				.executes(ctx -> showStatus(ctx.getSource())))
			.then(Commands.literal("summon")
				.executes(ctx -> toggleSummon(ctx.getSource())))
			.then(Commands.literal("restore")
				.executes(ctx -> restore(ctx.getSource())))
			.then(Commands.literal("allout")
				.executes(ctx -> allOutAttack(ctx.getSource())))
			.then(Commands.literal("baton")
				.then(Commands.argument("target", EntityArgument.player())
					.executes(ctx -> batonPass(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
			.then(Commands.literal("shadow")
				.executes(ctx -> spawnShadow(ctx.getSource(), 1))
				.then(Commands.argument("tier", IntegerArgumentType.integer(1, 3))
					.executes(ctx -> spawnShadow(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier")))))
			.then(Commands.literal("reaper")
				.executes(ctx -> spawnReaper(ctx.getSource())))
			.then(Commands.literal("compendium")
				.executes(ctx -> showCompendium(ctx.getSource())))
			.then(Commands.literal("awaken")
				.executes(ctx -> awakenPersona(ctx.getSource())))
			.then(Commands.literal("confidant")
				.executes(ctx -> showConfidants(ctx.getSource())))
			.then(Commands.literal("challenge")
				.then(Commands.literal("start")
					.executes(ctx -> startChallenge(ctx.getSource())))
				.then(Commands.literal("stop")
					.executes(ctx -> stopChallenge(ctx.getSource())))
				.then(Commands.literal("status")
					.executes(ctx -> statusChallenge(ctx.getSource()))))
			.then(Commands.literal("xp")
				.then(Commands.argument("amount", IntegerArgumentType.integer(1, 10000))
					.executes(ctx -> addXp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "amount")))))
			.then(Commands.literal("fuse")
				.then(Commands.literal("list")
					.executes(ctx -> listFusions(ctx.getSource())))
				.then(Commands.argument("first", StringArgumentType.word())
					.suggests(PERSONA_SUGGESTIONS)
					.then(Commands.argument("second", StringArgumentType.word())
						.suggests(PERSONA_SUGGESTIONS)
						.executes(ctx -> fusePersonas(
							ctx.getSource(),
							StringArgumentType.getString(ctx, "first"),
							StringArgumentType.getString(ctx, "second")
						)))))
			.then(Commands.literal("equip")
				.then(Commands.argument("id", StringArgumentType.word())
					.suggests(PERSONA_SUGGESTIONS)
					.executes(ctx -> equipPersona(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
			.then(Commands.literal("skill")
				.then(Commands.literal("select")
					.then(Commands.argument("index", IntegerArgumentType.integer(0, 16))
						.executes(ctx -> selectSkill(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "index")))))
				.then(Commands.literal("cast")
					.executes(ctx -> castSkill(ctx.getSource()))))
		);
	}

	private static int listPersonas(CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal("§6[PersonaCraft] Personas disponibles :"), false);
		for (Persona persona : PersonaRegistry.all()) {
			source.sendSuccess(() -> Component.literal(
				String.format("§e- %s §f(%s | %s | Lv.%d | HP %d / SP %d)",
					persona.id(), persona.name(), persona.arcana(), persona.level(), persona.maxHp(), persona.maxSp())
			), false);
		}
		return 1;
	}

	private static int showStatus(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		Persona p = state.getActivePersona();
		source.sendSuccess(() -> Component.literal(
			String.format("§b[PersonaCraft] %s §7(%s) §fLv.%d | XP %d/%d | HP %d/%d | SP %d/%d | Summon: %s",
				p.name(), p.arcana(), state.getLevel(), state.getCurrentXp(), state.getNextLevelXp(),
				state.getHp(), state.getMaxHp(), state.getSp(), state.getMaxSp(),
				state.isSummoned() ? "§aON" : "§cOFF")
		), false);
		for (int i = 0; i < p.skills().size(); i++) {
			Skill s = p.skills().get(i);
			String prefix = (i == state.getSelectedSkillIndex()) ? "§6> " : "§7  ";
			int idx = i;
			source.sendSuccess(() -> Component.literal(
				String.format("%s[%d] %s (%s, %d SP, pwr %d)", prefix, idx, s.name(), s.element(), s.spCost(), s.basePower())
			), false);
		}
		PersonaManager.syncToClient(player);
		return 1;
	}

	private static int equipPersona(CommandSourceStack source, String id) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		Persona persona = PersonaRegistry.get(id).orElse(null);
		if (persona == null) {
			source.sendFailure(Component.literal("§cPersona inconnue : " + id));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.equip(persona);
		PersonaManager.syncToClient(player);
		PersonaManager.sendToast(
			player,
			"PERSONA EQUIPPED",
			persona.name() + " (" + persona.arcana() + " Lv." + persona.level() + ")",
			0xFFE63946
		);
		source.sendSuccess(() -> Component.literal(
			String.format("§a[PersonaCraft] Persona équipée : §e%s §7(%s, Lv.%d)", persona.name(), persona.arcana(), persona.level())
		), false);
		return 1;
	}

	private static int toggleSummon(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.setSummoned(!state.isSummoned());
		PersonaManager.syncToClient(player);
		if (state.isSummoned()) {
			PersonaManager.sendToast(
				player,
				"SUMMONED!",
				state.getActivePersona().name() + " (" + state.getActivePersona().arcana() + ")",
				0xFF38BDF8
			);
		}
		source.sendSuccess(() -> Component.literal(
			state.isSummoned()
				? String.format("§b[PersonaCraft] %s invoquée !", state.getActivePersona().name())
				: String.format("§7[PersonaCraft] %s rappelée.", state.getActivePersona().name())
		), false);
		return 1;
	}

	private static int selectSkill(CommandSourceStack source, int index) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.selectSkill(index);
		Skill selected = state.getSelectedSkill();
		PersonaManager.syncToClient(player);
		if (selected != null) {
			source.sendSuccess(() -> Component.literal(
				String.format("§e[PersonaCraft] Skill sélectionné : %s (%d SP)", selected.name(), selected.spCost())
			), false);
		}
		return 1;
	}

	private static int castSkill(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		return CombatEngine.castSelectedSkill(player) ? 1 : 0;
	}

	private static int restore(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.restoreAll();
		PersonaManager.syncToClient(player);
		PersonaManager.sendToast(player, "RESTORED!", "HP & SP au maximum", 0xFF4ADE80);
		source.sendSuccess(() -> Component.literal("§a[PersonaCraft] HP, SP et cooldowns restaurés !"), false);
		return 1;
	}

	private static int allOutAttack(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		return CombatEngine.performAllOutAttack(player) ? 1 : 0;
	}

	private static int batonPass(CommandSourceStack source, ServerPlayer target) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		return CombatEngine.batonPass(player, target) ? 1 : 0;
	}

	private static int spawnShadow(CommandSourceStack source, int tier) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		ShadowEncounterManager.spawnShadow(player, tier);
		return 1;
	}

	private static int spawnReaper(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		ShadowEncounterManager.spawnReaper(player);
		return 1;
	}

	private static int showCompendium(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		var unlocked = state.getUnlockedPersonas();
		source.sendSuccess(() -> Component.literal(
			String.format("§9[Velvet Compendium] %d / %d Personas débloquées :", unlocked.size(), PersonaRegistry.all().size())
		), false);
		for (Persona p : PersonaRegistry.all()) {
			boolean has = unlocked.contains(p.id());
			source.sendSuccess(() -> Component.literal(
				String.format("%s %s §7(%s, Lv.%d)", has ? "§a[✓]" : "§8[ ]", p.name(), p.arcana(), p.level())
			), false);
		}
		return 1;
	}

	private static int awakenPersona(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		Persona current = state.getActivePersona();
		Persona evolved = PersonaEvolutionRegistry.getAwakenedForm(current.id()).orElse(null);
		if (evolved == null) {
			source.sendFailure(Component.literal("§c[PersonaCraft] " + current.name() + " n'a pas d'évolution d'éveil."));
			return 0;
		}
		if (state.getLevel() < PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL) {
			source.sendFailure(Component.literal(
				String.format("§e[PersonaCraft] Niveau %d requis pour éveiller %s (actuel: Lv.%d).",
					PersonaEvolutionRegistry.AWAKENING_MIN_LEVEL, current.name(), state.getLevel())
			));
			return 0;
		}
		state.equip(evolved);
		state.setSummoned(true);
		PersonaManager.markDirty(player);
		PersonaManager.syncToClient(player);
		player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.7, 0.9, 0.7, 0.12);
		player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.1f);
		PersonaManager.sendToast(
			player,
			"SECOND AWAKENING!",
			current.name() + " -> " + evolved.name() + " !",
			0xFFFACC15
		);
		source.sendSuccess(() -> Component.literal(
			String.format("§6[PersonaCraft] ÉVEIL ULTIME ! §e%s §fdevient §b%s §7(%s) !", current.name(), evolved.name(), evolved.arcana())
		), false);
		return 1;
	}

	private static int showConfidants(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		var activeArcana = state.getActivePersona().arcana();
		source.sendSuccess(() -> Component.literal("§b[Confidant Ranks] Arcana Bonds :"), false);
		for (var arcana : com.garlou.personacraft.persona.Arcana.values()) {
			int rank = state.getConfidantRank(arcana);
			if (rank > 1 || arcana == activeArcana) {
				source.sendSuccess(() -> Component.literal(
					String.format("§e- %s : §fRank %d/10 %s", arcana.name(), rank, arcana == activeArcana ? "§a(Active)" : "")
				), false);
			}
		}
		return 1;
	}

	private static int addXp(CommandSourceStack source, int amount) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		int levelsGained = state.addXp(amount);
		PersonaManager.syncToClient(player);
		if (levelsGained > 0) {
			PersonaManager.sendToast(
				player,
				"LEVEL UP!",
				state.getActivePersona().name() + " Lv." + state.getLevel(),
				0xFFA855F7
			);
		}
		source.sendSuccess(() -> Component.literal(
			String.format("§d[PersonaCraft] +%d XP (%s Lv.%d | %d/%d)",
				amount, state.getActivePersona().name(), state.getLevel(), state.getCurrentXp(), state.getNextLevelXp())
		), false);
		return 1;
	}

	private static int listFusions(CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal("§9[Velvet Room] Recettes de fusion :"), false);
		for (PersonaFusionRegistry.FusionRecipe recipe : PersonaFusionRegistry.allRecipes()) {
			source.sendSuccess(() -> Component.literal(
				String.format("§b- %s + %s -> §e%s", recipe.firstId(), recipe.secondId(), recipe.resultId())
			), false);
		}
		return 1;
	}

	private static int fusePersonas(CommandSourceStack source, String first, String second) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		Persona result = PersonaFusionRegistry.fuse(first, second).orElse(null);
		if (result == null) {
			source.sendFailure(Component.literal("§c[Velvet Room] Fusion impossible : " + first + " + " + second));
			return 0;
		}
		PlayerPersonaState state = PersonaManager.getOrCreate(player);
		state.equip(result);
		state.addXp(150);
		PersonaManager.markDirty(player);
		PersonaManager.syncToClient(player);
		PersonaManager.sendToast(
			player,
			"VELVET FUSION!",
			result.name() + " (Lv." + state.getLevel() + ")",
			0xFF60A5FA
		);
		source.sendSuccess(() -> Component.literal(
			String.format("§9[Velvet Room] §e%s + %s §f-> §b%s (Lv.%d) !", first, second, result.name(), state.getLevel())
		), false);
		return 1;
	}

	private static int startChallenge(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		return VelvetChallengeManager.startTrial(player) ? 1 : 0;
	}

	private static int stopChallenge(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		return VelvetChallengeManager.stopTrial(player) ? 1 : 0;
	}

	private static int statusChallenge(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Commande réservée aux joueurs."));
			return 0;
		}
		VelvetChallengeManager.showStatus(player);
		return 1;
	}
}
