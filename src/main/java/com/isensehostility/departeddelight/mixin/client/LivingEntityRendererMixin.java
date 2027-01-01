package com.isensehostility.departeddelight.mixin.client;

import com.isensehostility.departeddelight.client.GhostLook;
import com.isensehostility.departeddelight.guest.Ghosts;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//?}

/**
 * Draws ghosts the way Minecraft draws invisible teammates, as a see-through body, only brighter and repainted.
 * Because this happens in the shared renderer, it works for creatures from other mods too.
 */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    //? if >=1.21.9 {
    /*@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void departeddelight$extractGhost(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        boolean ghost = Ghosts.isGhost(entity);
        ((GhostLook.State) state).departeddelight$setGhost(ghost);
        if (ghost) {
            state.lightCoords = GhostLook.FULL_BRIGHT;
        }
    }

    @Inject(method = "isBodyVisible", at = @At("HEAD"), cancellable = true)
    private void departeddelight$seeThrough(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        GhostLook.current = null;
        if (GhostLook.isGhost(state)) {
            cir.setReturnValue(false);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void departeddelight$repaint(LivingEntityRenderState state, boolean visible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if (GhostLook.isGhost(state)) {
            GhostLook.current = GhostLook.of(((LivingEntityRenderer) (Object) this).getTextureLocation(state), -1);
            cir.setReturnValue(GhostLook.current.renderType());
        }
    }

    @ModifyConstant(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", constant = @Constant(intValue = 654311423))
    private int departeddelight$color(int color, LivingEntityRenderState state) {
        return GhostLook.isGhost(state) && GhostLook.current != null ? GhostLook.current.color() : color;
    }
    *///?} else {
    private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true)
    private int departeddelight$glow(int light, LivingEntity entity) {
        GhostLook.current = null;
        return Ghosts.isGhost(entity) ? GhostLook.FULL_BRIGHT : light;
    }

    @Inject(method = "isBodyVisible", at = @At("HEAD"), cancellable = true)
    private void departeddelight$seeThrough(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.isGhost(entity)) {
            cir.setReturnValue(false);
        }
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void departeddelight$repaint(LivingEntity entity, boolean visible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if (Ghosts.isGhost(entity)) {
            GhostLook.current = GhostLook.of(((EntityRenderer<LivingEntity>) (Object) this).getTextureLocation(entity), -1);
            cir.setReturnValue(GhostLook.current.renderType());
        }
    }

    //? if >=1.21 {
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"), index = 4)
    private int departeddelight$color(int color) {
        return GhostLook.current == null ? color : GhostLook.current.color();
    }
    //?}
    //?}
    //? if <1.21 {
    /*private static final String DRAW = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V";

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = DRAW), index = 4)
    private float departeddelight$red(float red) {
        return GhostLook.current == null ? red : GhostLook.current.red();
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = DRAW), index = 5)
    private float departeddelight$green(float green) {
        return GhostLook.current == null ? green : GhostLook.current.green();
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = DRAW), index = 6)
    private float departeddelight$blue(float blue) {
        return GhostLook.current == null ? blue : GhostLook.current.blue();
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = DRAW), index = 7)
    private float departeddelight$alpha(float alpha) {
        return GhostLook.current == null ? alpha : GhostLook.current.alpha();
    }
    *///?}
}
