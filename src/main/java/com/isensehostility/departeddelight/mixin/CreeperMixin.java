package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Creeper.class)
abstract class CreeperMixin {
    /** A creeper that is already next to a player would explode before the ghost cat can chase it off. */
    @ModifyVariable(method = "setSwellDir", at = @At("HEAD"), argsOnly = true)
    private int departeddelight$staysCalm(int direction) {
        Creeper self = (Creeper) (Object) this;
        boolean calm = direction > 0 && !self.isIgnited() && self.level() instanceof ServerLevel level && Ghosts.calms(level, self);
        return calm ? -1 : direction;
    }
}
