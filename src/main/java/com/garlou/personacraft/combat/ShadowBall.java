package com.garlou.personacraft.combat;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Le Bal des Ombres : trois actes lancés par une Invitation, le dernier avec un Scoriélin. */
public final class ShadowBall {
	private static final ResourceKey<LootTable> TREASURE = ResourceKey.create(Registries.LOOT_TABLE, PersonaCraft.id("gameplay/shadow_ball"));
	private static final int BREAK_TICKS = 60;
	private static final double LEAVE_DISTANCE = 64;
	private static final Map<UUID, Ball> ACTIVE = new HashMap<>();

	private static final class Ball {
		final ServerLevel level;
		final BlockPos origin;
		final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
		final List<Entity> mobs = new ArrayList<>();
		int act;
		int size = 1;
		int pause = 20;

		Ball(ServerPlayer host) {
			level = host.serverLevel();
			origin = host.blockPosition();
		}
	}

	private ShadowBall() {
	}

	public static boolean start(ServerPlayer player) {
		if (ACTIVE.containsKey(player.getUUID())) {
			PersonaService.deny(player, "ball_running");
			return false;
		}
		if (player.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
			PersonaService.deny(player, "ball_peaceful");
			return false;
		}
		Ball ball = new Ball(player);
		ball.bar.addPlayer(player);
		ball.bar.setName(Component.translatable("ball.personacraft.soon"));
		ACTIVE.put(player.getUUID(), ball);
		player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.5f, 0.8f);
		return true;
	}

	public static void clear() {
		ACTIVE.clear();
	}

	public static void tick(MinecraftServer server) {
		for (Iterator<Map.Entry<UUID, Ball>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Ball> entry = it.next();
			Ball ball = entry.getValue();
			ServerPlayer host = server.getPlayerList().getPlayer(entry.getKey());
			if (host == null || !host.isAlive() || host.level() != ball.level
				|| host.blockPosition().distSqr(ball.origin) > LEAVE_DISTANCE * LEAVE_DISTANCE) {
				if (host != null) {
					PersonaService.callout(host, Component.translatable("callout.personacraft.ball_lost"), Component.empty(), 0xFF9A93A8, false);
				}
				ball.mobs.forEach(Entity::discard);
				ball.bar.removeAllPlayers();
				it.remove();
				continue;
			}
			// On suit les entités elles-mêmes : peu importe qui ou quoi les tue, l'acte avance toujours.
			ball.mobs.removeIf(Entity::isRemoved);
			long alive = ball.mobs.stream().filter(Entity::isAlive).count();
			if (ball.act > 0 && alive > 0) {
				ball.bar.setProgress((float) alive / ball.size);
				continue;
			}
			if (--ball.pause > 0) {
				continue;
			}
			if (ball.act == 3) {
				win(host, ball);
				it.remove();
			} else {
				ball.act++;
				ball.pause = BREAK_TICKS;
				spawnAct(host, ball);
			}
		}
	}

	private static void spawnAct(ServerPlayer host, Ball ball) {
		List<EntityType<? extends Mob>> cast = switch (ball.act) {
			case 1 -> List.of(ModEntities.RIMELING, ModEntities.RIMELING);
			case 2 -> List.of(ModEntities.CINDERBELL, ModEntities.RIMELING, ModEntities.CINDERBELL);
			default -> List.of(ModEntities.SLAGLING);
		};
		ball.size = cast.size();
		double offset = host.getRandom().nextDouble() * Math.PI;
		for (int i = 0; i < cast.size(); i++) {
			BlockPos pos = findSpot(ball.level, host, offset + Math.PI * 2 * i / cast.size());
			Mob mob = cast.get(i).spawn(ball.level, pos, MobSpawnType.EVENT);
			if (mob != null) {
				mob.setPersistenceRequired();
				mob.setTarget(host);
				ball.mobs.add(mob);
				ball.level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY(0.5), mob.getZ(), 20, .4, .6, .4, .02);
			}
		}
		ball.bar.setProgress(1);
		ball.bar.setName(Component.translatable("ball.personacraft.act", ball.act));
		PersonaService.callout(host, Component.translatable("ball.personacraft.act", ball.act),
			Component.translatable("ball.personacraft.act." + ball.act), PersonaService.GOLD, false);
	}

	/** Cherche une case libre et posée au sol près du joueur : fonctionne aussi en grotte, à défaut ses pieds. */
	private static BlockPos findSpot(ServerLevel level, ServerPlayer host, double angle) {
		for (int radius = 7; radius >= 2; radius--) {
			BlockPos base = host.blockPosition().offset((int) Math.round(Math.cos(angle) * radius), 0, (int) Math.round(Math.sin(angle) * radius));
			for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
				BlockPos pos = base.above(dy);
				if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
					&& level.noCollision(ModEntities.SLAGLING.getSpawnAABB(pos.getX() + .5, pos.getY(), pos.getZ() + .5))) {
					return pos;
				}
			}
		}
		return host.blockPosition();
	}

	private static void win(ServerPlayer host, Ball ball) {
		ball.bar.removeAllPlayers();
		LootParams params = new LootParams.Builder(ball.level).withParameter(LootContextParams.ORIGIN, host.position())
			.withParameter(LootContextParams.THIS_ENTITY, host).create(LootContextParamSets.GIFT);
		ball.level.getServer().reloadableRegistries().getLootTable(TREASURE).getRandomItems(params)
			.forEach(stack -> host.getInventory().placeItemBackInInventory(stack));
		PersonaService.callout(host, Component.translatable("callout.personacraft.ball_won"),
			Component.translatable("callout.personacraft.ball_won.detail"), PersonaService.GOLD, true);
		PersonaService.award(host, "shadow_ball");
		PersonaService.addXp(host, 150);
		ball.level.playSound(null, host.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
	}
}
