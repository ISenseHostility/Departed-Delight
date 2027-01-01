package com.isensehostility.departeddelight.mixin.client;

//? if >=1.21.9 {
/*import com.isensehostility.departeddelight.client.GhostLook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Makes a ghost's saddle see-through. Older versions of Minecraft draw it together with the horse. ^/
@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerRendererMixin {
    @WrapOperation(method = "renderLayers*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType departeddelight$seeThrough(ResourceLocation texture, Operation<RenderType> original) {
        return GhostLook.current == null ? original.call(texture) : GhostLook.of(texture, -1).renderType();
    }
}
*///?}
