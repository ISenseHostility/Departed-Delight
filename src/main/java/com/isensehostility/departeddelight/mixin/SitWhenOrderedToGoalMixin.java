package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SitWhenOrderedToGoal.class)
abstract class SitWhenOrderedToGoalMixin {
    @Shadow
    @Final
    private TamableAnimal mob;

    /** Tamed animals sit down while their owner is offline. Ghosts have work to do. */
    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void departeddelight$neverSit(CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.isGhost(mob)) {
            cir.setReturnValue(false);
        }
    }
}
