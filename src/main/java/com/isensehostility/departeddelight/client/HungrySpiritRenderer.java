package com.isensehostility.departeddelight.client;

import com.isensehostility.departeddelight.DepartedDelight;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VexRenderer;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.entity.state.VexRenderState;
*///?} else {
import net.minecraft.world.entity.monster.Vex;
//?}

public class HungrySpiritRenderer extends VexRenderer {
    private static final ResourceLocation TEXTURE = DepartedDelight.id("textures/entity/hungry_spirit.png");

    public HungrySpiritRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(/*? if >=1.21.2 {*//*VexRenderState*//*?} else {*/Vex/*?}*/ spirit) {
        return TEXTURE;
    }
}
