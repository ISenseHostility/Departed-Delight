package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import com.isensehostility.departeddelight.guest.Tasting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
    //? if >=26.1 {
    /*private static final String INTERACT = "Lnet/minecraft/world/entity/Entity;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;";
    *///?} else {
    private static final String INTERACT = "Lnet/minecraft/world/entity/Entity;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";
    //?}

    /** Right before the creature itself would react, so that loader events and land claims are asked first. */
    @Inject(method = "interactOn", at = @At(value = "INVOKE", target = INTERACT), cancellable = true)
    private void departeddelight$interact(Entity target, InteractionHand hand, /*? if >=26.1 {*//*net.minecraft.world.phys.Vec3 location, *//*?}*/CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        boolean handled = target instanceof LivingEntity living && Ghosts.isGhost(living)
                ? Ghosts.interact(self, living)
                : Tasting.offer(self, target, hand);
        if (handled) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
