package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.world.entity.animal.ShoulderRidingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShoulderRidingEntity.class)
abstract class ShoulderRidingEntityMixin {
    /** On a shoulder a parrot stops ticking, so a ghost would miss dawn. */
    @Inject(method = "setEntityOnShoulder", at = @At("HEAD"), cancellable = true)
    private void departeddelight$keepFlying(CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.isGhost((ShoulderRidingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
