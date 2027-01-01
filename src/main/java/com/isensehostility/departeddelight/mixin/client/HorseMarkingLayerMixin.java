package com.isensehostility.departeddelight.mixin.client;

import com.isensehostility.departeddelight.client.GhostLook;
import com.isensehostility.departeddelight.client.GhostTextures;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The spots and stripes of a horse are a second texture on top of the first, and need the same new colors. */
@Mixin(HorseMarkingLayer.class)
abstract class HorseMarkingLayerMixin {
    //? if >=1.21.9 {
    /*private static final String RENDER = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HorseRenderState;FF)V";
    private static final String TRANSLUCENT = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityTranslucent(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/rendertype/RenderType;";
    *///?} else {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V";
    private static final String TRANSLUCENT = "Lnet/minecraft/client/renderer/RenderType;entityTranslucent(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;";
    //?}

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = TRANSLUCENT))
    private ResourceLocation departeddelight$repaint(ResourceLocation texture) {
        ResourceLocation repainted = GhostLook.current == null ? null : GhostTextures.get(texture);
        return repainted == null ? texture : repainted;
    }
}
