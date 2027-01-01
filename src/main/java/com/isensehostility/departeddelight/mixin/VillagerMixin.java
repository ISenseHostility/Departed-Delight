package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import com.isensehostility.departeddelight.guest.LastTrade;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class VillagerMixin {
    /** A ghost has no bed, job or gossip to get back to, so its daily schedule never starts. */
    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
    private void departeddelight$skipSchedule(CallbackInfo ci) {
        if (Ghosts.isGhost((Villager) (Object) this)) {
            ci.cancel();
        }
    }

    /** Also called on the client when a villager dies, where asking for its offers is an error. */
    @Inject(method = "resetSpecialPrices", at = @At("TAIL"))
    private void departeddelight$keepDiscount(CallbackInfo ci) {
        Villager self = (Villager) (Object) this;
        if (!self.level().isClientSide() && Ghosts.isGhost(self)) {
            LastTrade.discount(self);
        }
    }

    /** Lightning would turn the ghost into a witch that is very much alive. */
    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void departeddelight$ignoreLightning(CallbackInfo ci) {
        if (Ghosts.isGhost((Villager) (Object) this)) {
            ci.cancel();
        }
    }
}
