package com.isensehostility.departeddelight.mixin.client;

import com.isensehostility.departeddelight.client.GhostLook;
import com.isensehostility.departeddelight.guest.Ghosts;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.9 {
/*import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
*///?} else {
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
//?}

/** Makes what a ghost wears, such as a villager's clothes, as see-through as the ghost itself. */
@Mixin(RenderLayer.class)
abstract class RenderLayerMixin {
    //? if >=1.21.9 {
    /*@Inject(method = "renderColoredCutoutModel", at = @At("HEAD"), cancellable = true)
    private static <S extends LivingEntityRenderState> void departeddelight$seeThrough(
            Model<? super S> model, ResourceLocation texture, PoseStack pose, SubmitNodeCollector collector, int light, S state, int color, int order, CallbackInfo ci) {
        if (GhostLook.isGhost(state)) {
            GhostLook look = GhostLook.of(texture, color);
            collector.order(order).submitModel(model, state, pose, look.renderType(), GhostLook.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    look.color(), null, state.outlineColor/^? if <26.3 {^//^, null^//^?}^/);
            ci.cancel();
        }
    }
    *///?} elif >=1.21 {
    @Inject(method = "renderColoredCutoutModel", at = @At("HEAD"), cancellable = true)
    private static <T extends LivingEntity> void departeddelight$seeThrough(
            EntityModel<T> model, ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light, T entity, int color, CallbackInfo ci) {
        if (Ghosts.isGhost(entity)) {
            GhostLook look = GhostLook.of(texture, color);
            model.renderToBuffer(pose, buffers.getBuffer(look.renderType()), GhostLook.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, look.color());
            ci.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "renderColoredCutoutModel", at = @At("HEAD"), cancellable = true)
    private static <T extends LivingEntity> void departeddelight$seeThrough(
            EntityModel<T> model, ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light, T entity, float red, float green, float blue, CallbackInfo ci) {
        if (Ghosts.isGhost(entity)) {
            GhostLook look = GhostLook.of(texture, (int) (red * 255) << 16 | (int) (green * 255) << 8 | (int) (blue * 255));
            model.renderToBuffer(pose, buffers.getBuffer(look.renderType()), GhostLook.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    look.red(), look.green(), look.blue(), look.alpha());
            ci.cancel();
        }
    }
    *///?}
}
