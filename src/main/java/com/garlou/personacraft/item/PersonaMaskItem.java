package com.garlou.personacraft.item;

import com.garlou.personacraft.persona.Persona;
import com.garlou.personacraft.persona.PersonaManager;
import com.garlou.personacraft.persona.PersonaRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A Persona mask item that, when right-clicked, equips the linked Persona to the player.
 * Dropped by Shadow mobs on death; also obtainable via commands.
 */
public class PersonaMaskItem extends Item {

	private final String personaId;

	public PersonaMaskItem(String personaId, Properties properties) {
		super(properties.stacksTo(1));
		this.personaId = personaId;
	}

	public String getPersonaId() {
		return personaId;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide) {
			return InteractionResultHolder.success(player.getItemInHand(hand));
		}
		ServerPlayer serverPlayer = (ServerPlayer) player;
		Persona persona = PersonaRegistry.get(personaId).orElse(null);
		if (persona == null) {
			serverPlayer.sendSystemMessage(Component.literal(
				"\u00a7c[PersonaCraft] Persona inconnue dans ce masque : " + personaId
			));
			return InteractionResultHolder.fail(player.getItemInHand(hand));
		}
		PersonaManager.getOrCreate(serverPlayer).equip(persona);
		PersonaManager.syncToClient(serverPlayer);
		serverPlayer.sendSystemMessage(Component.literal(
			String.format("\u00a7a[PersonaCraft] Persona \u00a7e%s\u00a7a (\u00a77%s\u00a7a, Lv.%d) equip\u00e9e !",
				persona.name(), persona.arcana(), persona.level())
		));
		// Consume one mask
		player.getItemInHand(hand).shrink(1);
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		PersonaRegistry.get(personaId).ifPresent(p -> {
			tooltip.add(Component.literal("\u00a77Arcane : \u00a7e" + p.arcana()));
			tooltip.add(Component.literal("\u00a77Niveau : \u00a7f" + p.level()));
			tooltip.add(Component.literal("\u00a77HP max : \u00a7a" + p.maxHp() + "  SP max : \u00a7b" + p.maxSp()));
			tooltip.add(Component.literal("\u00a78Clic-droit pour equiper."));
		});
	}
}
