package com.garlou.personacraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Predicate;

/** Objet à clic droit. Son infobulle, obligatoire, dit toujours à quoi il sert : clé « &lt;item&gt;.tooltip ». */
public class ActionItem extends Item {
	private final Predicate<ServerPlayer> action;

	public ActionItem(int stackSize, Predicate<ServerPlayer> action) {
		super(new Properties().stacksTo(stackSize));
		this.action = action;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer server && action.test(server)) {
			player.awardStat(Stats.ITEM_USED.get(this));
			player.getCooldowns().addCooldown(this, 10);
			stack.consume(1, player);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		String key = getDescriptionId().contains(".mask_") ? "item.personacraft.mask.tooltip" : getDescriptionId() + ".tooltip";
		lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
	}
}
