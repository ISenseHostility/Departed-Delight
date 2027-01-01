package com.isensehostility.departeddelight.mixin;

import com.isensehostility.departeddelight.guest.Ghosts;
import com.isensehostility.departeddelight.guest.Keepsake;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void departeddelight$tickGhost(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.tickCount % 20 == 0 && self.level() instanceof ServerLevel level && self.isAlive() && Ghosts.isGhost(self)) {
            Ghosts.tick(level, self);
        }
    }

    /** Before anything drops: ghosts leave nothing, and everyone worth remembering leaves a keepsake. */
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void departeddelight$leaveKeepsake(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }
        if (Ghosts.isGhost(self)) {
            ci.cancel();
        } else if (self instanceof ServerPlayer player) {
            // Goes into the inventory first, so that grave mods keep it with everything else.
            ItemStack locket = Keepsake.ofPlayer(level, player);
            if (!locket.isEmpty() && !player.getInventory().add(locket)) {
                Compat.drop(player, locket);
            }
        } else {
            ItemStack keepsake = Keepsake.of(level, self);
            if (!keepsake.isEmpty()) {
                Compat.drop(self, keepsake).setUnlimitedLifetime();
            }
        }
    }

    /** Honored ghosts walk on water. Runs on the client too, which moves ridden horses itself. */
    @Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
    private void departeddelight$walkOnWater(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if (fluid.is(FluidTags.WATER) && Ghosts.isHonored((LivingEntity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    //? if >=26.1 {
    /*/^* Since Minecraft 26 the surface to stand on belongs to the creature. Half a block high, as for striders. ^/
    @Inject(method = "getLiquidCollisionShape", at = @At("HEAD"), cancellable = true)
    private void departeddelight$waterSurface(CallbackInfoReturnable<net.minecraft.world.phys.shapes.VoxelShape> cir) {
        if (Ghosts.isHonored((LivingEntity) (Object) this)) {
            cir.setReturnValue(net.minecraft.world.phys.shapes.Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0));
        }
    }
    *///?}
}
