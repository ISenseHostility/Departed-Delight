package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class MobMixin {
    /** Whatever a ghost picked up would be gone at dawn, including the crops it harvests. */
    @Inject(method = "canPickUpLoot", at = @At("HEAD"), cancellable = true)
    private void departeddelight$leaveItems(CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.isGhost((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
