package com.garlou.personacraft.persona;

import com.garlou.personacraft.PersonaCraft;
import com.garlou.personacraft.combat.VelvetChallengeManager;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Lane B PersonaCraft items: Phantom Mask (summon + SP) and Velvet SP Drop (SP/HP restore).
 */
public final class PersonaItems {
	public static final Item PHANTOM_MASK = register("phantom_mask", new PhantomMaskItem(new Item.Properties().stacksTo(1)));
	public static final Item VELVET_SP_DROP = register("velvet_sp_drop", new VelvetSpDropItem(new Item.Properties().stacksTo(16)));
	public static final Item VELVET_SKILL_CARD = register("velvet_skill_card", new VelvetSkillCardItem(new Item.Properties().stacksTo(16)));
	public static final Item VELVET_KEY = register("velvet_key", new VelvetKeyItem(new Item.Properties().stacksTo(4)));

	private PersonaItems() {
	}

	private static Item register(String name, Item item) {
		return Registry.register(
			BuiltInRegistries.ITEM,
			ResourceLocation.fromNamespaceAndPath(PersonaCraft.MOD_ID, name),
			item
		);
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
			entries.accept(PHANTOM_MASK);
			entries.accept(VELVET_SP_DROP);
			entries.accept(VELVET_SKILL_CARD);
			entries.accept(VELVET_KEY);
		});
	}

	private static final class PhantomMaskItem extends Item {
		private PhantomMaskItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
				PlayerPersonaState state = PersonaManager.getOrCreate(serverPlayer);
				state.setSummoned(!state.isSummoned());
				state.heal(0, 10);
				PersonaManager.markDirty(serverPlayer);
				PersonaManager.syncToClient(serverPlayer);
				if (state.isSummoned()) {
					PersonaManager.sendToast(
						serverPlayer,
						"SUMMONED!",
						state.getActivePersona().name() + " (+10 SP)",
						0xFF38BDF8
					);
				}
				level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.15f);
				player.getCooldowns().addCooldown(this, 40);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
	}

	private static final class VelvetSpDropItem extends Item {
		private VelvetSpDropItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
				PlayerPersonaState state = PersonaManager.getOrCreate(serverPlayer);
				state.heal(30, 30);
				PersonaManager.markDirty(serverPlayer);
				PersonaManager.syncToClient(serverPlayer);
				PersonaManager.sendToast(serverPlayer, "VELVET DROP!", "+30 HP / +30 SP", 0xFF4ADE80);
				level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.3f);
				serverPlayer.sendSystemMessage(Component.literal("§a[PersonaCraft] Velvet SP Drop utilisé : +30 HP / +30 SP !"));
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				player.getCooldowns().addCooldown(this, 20);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
	}

	private static final class VelvetSkillCardItem extends Item {
		private VelvetSkillCardItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
				PlayerPersonaState state = PersonaManager.getOrCreate(serverPlayer);
				int levelsGained = state.addXp(100);
				PersonaManager.markDirty(serverPlayer);
				PersonaManager.syncToClient(serverPlayer);
				PersonaManager.sendToast(
					serverPlayer,
					levelsGained > 0 ? "LEVEL UP!" : "SKILL CARD!",
					state.getActivePersona().name() + " (+100 XP -> Lv." + state.getLevel() + ")",
					0xFFA855F7
				);
				level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9f, 1.25f);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				player.getCooldowns().addCooldown(this, 20);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
	}

	private static final class VelvetKeyItem extends Item {
		private VelvetKeyItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
				if (VelvetChallengeManager.startTrial(serverPlayer)) {
					if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
					player.getCooldowns().addCooldown(this, 60);
				} else {
					VelvetChallengeManager.showStatus(serverPlayer);
				}
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
	}
}
