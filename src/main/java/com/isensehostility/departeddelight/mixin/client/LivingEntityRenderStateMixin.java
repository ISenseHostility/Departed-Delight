package com.isensehostility.departeddelight.mixin.client;

//? if >=1.21.9 {
/*import com.isensehostility.departeddelight.client.GhostLook;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class LivingEntityRenderStateMixin implements GhostLook.State {
    @Unique
    private boolean departeddelight$ghost;

    @Override
    public void departeddelight$setGhost(boolean ghost) {
        departeddelight$ghost = ghost;
    }

    @Override
    public boolean departeddelight$isGhost() {
        return departeddelight$ghost;
    }
}
*///?}
