package com.garlou.personacraft.combat;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.net.Net;
import com.garlou.personacraft.persona.Affinity;
import com.garlou.personacraft.persona.Element;
import com.garlou.personacraft.persona.PersonaService;
import com.garlou.personacraft.persona.PlayerPersona;
import com.garlou.personacraft.persona.Skill;
import com.garlou.personacraft.registry.ModEffects;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Règles de combat : faiblesse ou critique = cible CHANCELANTE + ENCORE (skill suivant moitié prix, sans recharge, +25 %).
 * Tous les ennemis engagés chancellent = GRAND FINAL.
 */
public final class CombatEngine {
	public static final ResourceKey<DamageType> SKILL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, PersonaCraft.id("skill"));
	/** Posé sur une cible achevée par un Grand Final : son masque tombe à coup sûr. */
	public static final String FINALE_TAG = "personacraft.finale";
	public static final double RANGE = 18;
	private static final double AREA_RADIUS = 4.5;
	private static final double FINALE_RADIUS = 12;
	private static final int STAGGER_TICKS = 120;
	private static final int ENCORE_TICKS = 100;
	private static final int CAST_DELAY = 7;
	private static final int FINALE_DELAY = 18;

	private record Pending(long at, Runnable run) {
	}

	private static final List<Pending> PENDING = new ArrayList<>();

	private CombatEngine() {
	}

	public static void clear() {
		PENDING.clear();
	}

	public static void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		List<Pending> due = PENDING.stream().filter(p -> p.at <= now).toList();
		PENDING.removeAll(due);
		due.forEach(p -> p.run.run());
	}

	private static void later(ServerPlayer player, int ticks, Runnable run) {
		ServerLevel level = player.serverLevel();
		PENDING.add(new Pending(PersonaService.now(player) + ticks, () -> {
			if (player.isAlive() && !player.hasDisconnected() && player.level() == level) {
				run.run();
			}
		}));
	}

	// ------------------------------------------------------------------ Skills

	public static void cast(ServerPlayer player) {
		PlayerPersona state = PersonaService.state(player);
		if (!state.knows(state.selected)) {
			return;
		}
		Skill skill = state.persona().skills().get(state.selected).skill();
		long now = PersonaService.now(player);
		boolean encore = state.encoreEnd > now;
		int cost = cost(skill, encore);
		if (!encore && state.cooldownEnd.getOrDefault(skill.id(), 0L) > now) {
			return; // le HUD montre déjà la recharge
		}
		if (state.focus < cost) {
			PersonaService.deny(player, "no_focus");
			return;
		}
		LivingEntity target = null;
		if (skill.element() != Element.SUPPORT) {
			target = findTarget(player);
			if (target == null) {
				PersonaService.deny(player, "no_target");
				return; // rien n'est dépensé
			}
		}
		state.addFocus(-cost);
		state.encoreEnd = 0;
		state.cooldownEnd.put(skill.id(), now + skill.cooldown());
		PersonaService.summon(player, true);
		PersonaService.sync(player);

		int level = state.progress().level;
		LivingEntity aimed = target;
		later(player, CAST_DELAY, () -> {
			if (aimed == null) {
				heal(player, skill, level);
			} else if (aimed.isAlive()) {
				strike(player, skill, level, aimed, encore);
			}
		});
	}

	public static int cost(Skill skill, boolean encore) {
		return encore ? (skill.cost() + 1) / 2 : skill.cost();
	}

	private static void heal(ServerPlayer player, Skill skill, int level) {
		float amount = skill.power() + level * 0.4f;
		player.heal(amount);
		burst(player.serverLevel(), Element.SUPPORT, player, 14);
		show(player, new Net.Hit(player.getId(), amount, Net.Hit.Kind.HEAL, Element.SUPPORT.color));
	}

	private static void strike(ServerPlayer player, Skill skill, int level, LivingEntity aimed, boolean encore) {
		List<LivingEntity> targets = new ArrayList<>(List.of(aimed));
		if (skill.area()) {
			player.serverLevel().getEntitiesOfClass(LivingEntity.class, aimed.getBoundingBox().inflate(AREA_RADIUS),
				e -> e != aimed && e instanceof Enemy && validTarget(player, e)).forEach(targets::add);
		}
		boolean gainedEncore = false;
		for (LivingEntity target : targets) {
			Affinity affinity = Affinities.of(target, skill.element());
			burst(player.serverLevel(), skill.element(), target, 16);
			if (affinity == Affinity.BLOCK) {
				show(target, new Net.Hit(target.getId(), 0, Net.Hit.Kind.BLOCK, 0xFF9A93A8));
				continue;
			}
			boolean critical = skill.element() == Element.PHYSICAL && player.getRandom().nextFloat() < 0.25f;
			boolean staggered = isStaggered(target);
			float damage = skill.power() * (1 + 0.06f * (level - 1)) * affinity.multiplier;
			damage *= (critical ? 1.5f : 1) * (encore ? 1.25f : 1) * (staggered ? 1.25f : 1);
			hurt(player, target, damage);
			show(target, new Net.Hit(target.getId(), damage, critical ? Net.Hit.Kind.CRITICAL : switch (affinity) {
				case WEAK -> Net.Hit.Kind.WEAK;
				case RESIST -> Net.Hit.Kind.RESIST;
				default -> Net.Hit.Kind.NORMAL;
			}, skill.element().color));
			if (!target.isAlive()) {
				continue;
			}
			if (skill.element() == Element.FIRE) {
				target.igniteForSeconds(2);
			} else if (skill.element() == Element.ICE) {
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
			}
			// Une cible déjà au sol ne redonne pas d'Encore : il faut passer à la suivante.
			if (!staggered && (critical || affinity == Affinity.WEAK)) {
				stagger(target);
				gainedEncore = true;
			}
		}
		if (gainedEncore) {
			grantEncore(player);
			PersonaService.sync(player);
		}
	}

	private static void grantEncore(ServerPlayer player) {
		PlayerPersona state = PersonaService.state(player);
		state.encoreEnd = PersonaService.now(player) + ENCORE_TICKS;
		state.cooldownEnd.clear();
		player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, 1.6f);
	}

	private static void hurt(ServerPlayer player, LivingEntity target, float amount) {
		target.invulnerableTime = 0;
		target.hurt(player.damageSources().source(SKILL_DAMAGE, player), amount);
	}

	public static boolean isStaggered(LivingEntity entity) {
		return entity.hasEffect(ModEffects.STAGGERED);
	}

	private static void stagger(LivingEntity target) {
		target.addEffect(new MobEffectInstance(ModEffects.STAGGERED, STAGGER_TICKS));
		if (target instanceof Creeper creeper) {
			creeper.setSwellDir(-1);
		}
		target.level().playSound(null, target.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 0.8f, 0.8f);
	}

	// ------------------------------------------------------------------ Grand Final

	private static List<Mob> staggeredEnemies(ServerPlayer player) {
		return player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FINALE_RADIUS),
			m -> m instanceof Enemy && m.isAlive() && isStaggered(m));
	}

	public static boolean finaleReady(ServerPlayer player) {
		if (PersonaService.state(player).finaleLock > PersonaService.now(player)) {
			return false;
		}
		return !staggeredEnemies(player).isEmpty() && player.serverLevel().getEntitiesOfClass(Mob.class,
			player.getBoundingBox().inflate(FINALE_RADIUS),
			m -> m instanceof Enemy && m.isAlive() && !isStaggered(m) && m.getTarget() == player).isEmpty();
	}

	public static void finale(ServerPlayer player) {
		PlayerPersona state = PersonaService.state(player);
		if (!finaleReady(player)) {
			PersonaService.deny(player, "no_finale");
			return;
		}
		List<Mob> targets = staggeredEnemies(player);
		targets.forEach(CombatEngine::stagger); // fige les cibles jusqu'à l'impact
		state.finaleLock = PersonaService.now(player) + FINALE_DELAY + 10;
		state.finaleReady = false;
		state.encoreEnd = 0;
		PersonaService.summon(player, true);
		PersonaService.callout(player, Component.translatable("callout.personacraft.finale"), state.persona().label(),
			PersonaService.GOLD, true);
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
		PersonaService.sync(player);
		float damage = 22 + state.progress().level * 1.5f;
		later(player, FINALE_DELAY, () -> {
			ServerLevel level = player.serverLevel();
			for (Mob target : targets) {
				if (!target.isAlive()) {
					continue;
				}
				target.addTag(FINALE_TAG);
				level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.5), target.getZ(), 3, .4, .4, .4, 0);
				hurt(player, target, damage);
				target.removeTag(FINALE_TAG);
				target.removeEffect(ModEffects.STAGGERED);
				show(target, new Net.Hit(target.getId(), damage, Net.Hit.Kind.CRITICAL, PersonaService.GOLD));
			}
			level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
		});
	}

	/** Multijoueur : donne son Encore à l'allié le plus proche. */
	public static void relay(ServerPlayer player) {
		PlayerPersona state = PersonaService.state(player);
		if (state.encoreEnd <= PersonaService.now(player)) {
			PersonaService.deny(player, "no_encore");
			return;
		}
		ServerPlayer ally = player.serverLevel().getPlayers(p -> p != player && p.isAlive() && p.distanceTo(player) < 16
				&& PersonaService.state(p).awakened()).stream()
			.min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
		if (ally == null) {
			PersonaService.deny(player, "no_ally");
			return;
		}
		state.encoreEnd = 0;
		PersonaService.sync(player);
		PersonaService.state(ally).addFocus(10);
		grantEncore(ally);
		PersonaService.sync(ally);
		PersonaService.callout(ally, Component.translatable("callout.personacraft.relay"), player.getDisplayName(), PersonaService.TEAL, false);
	}

	// ------------------------------------------------------------------ Ciblage et effets

	/** Partagé avec le réticule client, pour que ce qui est affiché soit ce qui est touché. */
	public static LivingEntity findTarget(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1);
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
				e -> validTarget(player, e) && aim(eye, look, e) > 0 && player.hasLineOfSight(e)).stream()
			.max(Comparator.comparingDouble(e -> aim(eye, look, e))).orElse(null);
	}

	private static boolean validTarget(Player player, LivingEntity e) {
		return e != player && e.isAlive() && e.isAttackable() && !(e instanceof Player) && !(e instanceof ArmorStand)
			&& !(e instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && !e.isPassengerOfSameVehicle(player);
	}

	/** Score de visée, positif si la cible est dans le cône ; les hostiles sont prioritaires et plus tolérants. */
	private static double aim(Vec3 eye, Vec3 look, LivingEntity e) {
		Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
		double distance = to.length();
		if (distance > RANGE) {
			return -1;
		}
		boolean enemy = e instanceof Enemy;
		double angle = Math.acos(Math.clamp(to.scale(1 / Math.max(distance, 0.01)).dot(look), -1, 1));
		double tolerance = Math.atan2(Math.max(e.getBbWidth(), e.getBbHeight()) / 2, distance) + (enemy ? 0.16 : 0);
		return (tolerance - angle) + (enemy && angle < tolerance ? 1 : 0);
	}

	private static void show(LivingEntity around, Net.Hit hit) {
		for (ServerPlayer viewer : PlayerLookup.around((ServerLevel) around.level(), around.position(), 32)) {
			if (ServerPlayNetworking.canSend(viewer, Net.Hit.TYPE)) {
				ServerPlayNetworking.send(viewer, hit);
			}
		}
	}

	public static ParticleOptions particle(Element element) {
		return switch (element) {
			case PHYSICAL -> ParticleTypes.CRIT;
			case FIRE -> ParticleTypes.FLAME;
			case ICE -> ParticleTypes.SNOWFLAKE;
			case SHADOW -> ParticleTypes.WITCH;
			case LIGHT -> ParticleTypes.END_ROD;
			case ALMIGHTY -> ParticleTypes.SOUL_FIRE_FLAME;
			case SUPPORT -> ParticleTypes.HAPPY_VILLAGER;
		};
	}

	private static SoundEvent sound(Element element) {
		return switch (element) {
			case PHYSICAL -> SoundEvents.PLAYER_ATTACK_SWEEP;
			case FIRE -> SoundEvents.FIRECHARGE_USE;
			case ICE -> SoundEvents.GLASS_BREAK;
			case SHADOW -> SoundEvents.ILLUSIONER_CAST_SPELL;
			case LIGHT, SUPPORT -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case ALMIGHTY -> SoundEvents.TRIDENT_THUNDER.value();
		};
	}

	/** Spirale ascendante autour de la cible plus éclat central. */
	public static void burst(ServerLevel level, Element element, LivingEntity target, int count) {
		ParticleOptions particle = particle(element);
		double radius = target.getBbWidth() * 0.8 + 0.2;
		for (int i = 0; i < count; i++) {
			double a = i * Math.PI * 4 / count;
			level.sendParticles(particle, target.getX() + Math.cos(a) * radius, target.getY() + target.getBbHeight() * i / count,
				target.getZ() + Math.sin(a) * radius, 1, 0, 0, 0, 0.01);
		}
		level.sendParticles(particle, target.getX(), target.getY(0.6), target.getZ(), count, .25, .3, .25, .08);
		level.playSound(null, target.blockPosition(), sound(element), SoundSource.PLAYERS, 0.8f, 0.95f + level.random.nextFloat() * 0.15f);
	}
}
