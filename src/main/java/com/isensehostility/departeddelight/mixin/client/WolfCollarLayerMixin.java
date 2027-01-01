package com.isensehostility.departeddelight.mixin.client;

//? if >=26.1 {
/*import com.isensehostility.departeddelight.client.GhostLook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.layers.WolfCollarLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/^* Draws the collar over a ghostly wolf instead of under it, where its color would fade. Older versions of Minecraft draw it like other layers. ^/
@Mixin(WolfCollarLayer.class)
abstract class WolfCollarLayerMixin {
    private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/WolfRenderState;FF)V";

    @WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityCutout(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType departeddelight$seeThrough(ResourceLocation texture, Operation<RenderType> original) {
        return GhostLook.current == null ? original.call(texture) : new GhostLook(texture, -1).renderType();
    }

    @ModifyArg(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel"), index = 4)
    private int departeddelight$glow(int light) {
        return GhostLook.current == null ? light : GhostLook.FULL_BRIGHT;
    }
}
*///?}
