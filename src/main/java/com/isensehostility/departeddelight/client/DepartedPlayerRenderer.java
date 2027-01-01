package com.isensehostility.departeddelight.client;

import com.isensehostility.departeddelight.entity.DepartedPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.2 {
/*import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.PlayerSkin;
*///?} else {
import net.minecraft.client.model.PlayerModel;
//?}

/** Draws a departed player with their own skin while they are online, and a default skin otherwise. */
//? if >=1.21.2 {
/*public class DepartedPlayerRenderer extends HumanoidMobRenderer<DepartedPlayer, AvatarRenderState, PlayerModel> {
    public DepartedPlayerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public void extractRenderState(DepartedPlayer ghost, AvatarRenderState state, float partialTick) {
        super.extractRenderState(ghost, state, partialTick);
        PlayerInfo info = playerInfo(ghost);
        state.skin = info == null ? DefaultPlayerSkin.get(ghost.getUUID()) : info.getSkin();
    }

    @Override
    public ResourceLocation getTextureLocation(AvatarRenderState state) {
        return state.skin.body().texturePath();
    }
*///?} else {
public class DepartedPlayerRenderer extends HumanoidMobRenderer<DepartedPlayer, PlayerModel<DepartedPlayer>> {
    public DepartedPlayerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(DepartedPlayer ghost) {
        PlayerInfo info = playerInfo(ghost);
        //? if >=1.21 {
        return info == null ? DefaultPlayerSkin.get(ghost.getUUID()).texture() : info.getSkin().texture();
        //?} else {
        /*return info == null ? DefaultPlayerSkin.getDefaultSkin(ghost.getUUID()) : info.getSkinLocation();
        *///?}
    }
//?}

    private static PlayerInfo playerInfo(DepartedPlayer ghost) {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null || ghost.getCustomName() == null ? null : connection.getPlayerInfo(ghost.getCustomName().getString());
    }
}
