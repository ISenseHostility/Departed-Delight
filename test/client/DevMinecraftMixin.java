package com.isensehostility.departeddelight.mixin.client;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
abstract class DevMinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void dev$tick(CallbackInfo ci) { com.isensehostility.departeddelight.devtest.Shots.tick(); }
}
