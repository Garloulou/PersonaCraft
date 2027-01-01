package com.garlou.personacraft.mixin;

import com.garlou.personacraft.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Une créature chancelante ne réfléchit plus, ne bouge plus, n'attaque plus. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
	private void personacraft$staggered(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self instanceof Player) && self.hasEffect(ModEffects.STAGGERED)) {
			cir.setReturnValue(true);
		}
	}
}
