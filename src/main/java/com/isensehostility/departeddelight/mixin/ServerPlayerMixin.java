package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    /** The saddle is part of the ghost and cannot be taken off. Camels only share this method with horses. */
    @Inject(method = "openHorseInventory", at = @At("HEAD"), cancellable = true)
    private void departeddelight$keepSaddle(AbstractHorse horse, Container inventory, CallbackInfo ci) {
        if (Ghosts.isGhost(horse)) {
            ci.cancel();
        }
    }
}
