package com.garlou.personacraft.command;

import com.garlou.personacraft.combat.ShadowBall;
import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.PersonaStore;
import com.garlou.personacraft.persona.Personas;
import com.garlou.personacraft.persona.PlayerPersona;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Commandes de test, réservées aux opérateurs. En jeu normal, tout passe par les objets, les touches et le menu. */
public final class PersonaCommand {
	private PersonaCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("persona").requires(s -> s.hasPermission(2))
			.then(Commands.literal("unlock").then(Commands.argument("id", StringArgumentType.word())
				.suggests((c, b) -> SharedSuggestionProvider.suggest(Personas.all().stream().map(Persona::id), b))
				.executes(c -> {
					String id = StringArgumentType.getString(c, "id");
					if (Personas.get(id) == null) {
						c.getSource().sendFailure(Component.translatable("command.personacraft.unknown", id));
						return 0;
					}
					PersonaService.unlock(c.getSource().getPlayerOrException(), id);
					return 1;
				})))
			.then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, Personas.MAX_LEVEL))
				.executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					PlayerPersona state = PersonaService.state(player);
					if (!state.awakened()) {
						c.getSource().sendFailure(Component.translatable("message.personacraft.not_awakened"));
						return 0;
					}
					state.progress().level = IntegerArgumentType.getInteger(c, "level");
					state.progress().xp = 0;
					state.selected = 0;
					state.focus = state.maxFocus();
					PersonaService.sync(player);
					return 1;
				})))
			.then(Commands.literal("ball").executes(c -> ShadowBall.start(c.getSource().getPlayerOrException()) ? 1 : 0))
			.then(Commands.literal("reset").executes(c -> {
				ServerPlayer player = c.getSource().getPlayerOrException();
				PersonaStore.of(player.server).reset(player.getUUID());
				PersonaService.sync(player);
				return 1;
			})));
	}
}
