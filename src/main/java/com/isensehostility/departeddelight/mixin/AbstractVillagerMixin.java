package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import com.isensehostility.departeddelight.guest.LastTrade;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
    @Inject(method = "notifyTrade", at = @At("TAIL"))
    private void departeddelight$onlyOneTrade(MerchantOffer offer, CallbackInfo ci) {
        AbstractVillager self = (AbstractVillager) (Object) this;
        if (Ghosts.isGhost(self)) {
            LastTrade.afterTrade(self);
        }
    }
}
