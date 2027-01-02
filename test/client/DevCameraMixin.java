package com.isensehostility.departeddelight.mixin.client;
//? if =1.21.1 {
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Camera.class)
abstract class DevCameraMixin {
    @Shadow protected abstract void setPosition(Vec3 p);
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Inject(method = "setup", at = @At("TAIL"))
    private void dev$setup(BlockGetter level, Entity e, boolean detached, boolean mirrored, float t, CallbackInfo ci) {
        Vec3 o = com.isensehostility.departeddelight.devtest.Shots.cameraOffset();
        if (o == null) return;
        Vec3 f = e.getPosition(t).add(0.3, 0.35, 0), c = f.add(o), d = f.subtract(c);
        setPosition(c);
        setRotation((float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    }
}
//?}
