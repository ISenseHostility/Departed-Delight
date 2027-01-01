package com.isensehostility.departeddelight.client;

import com.isensehostility.departeddelight.table.MemorialTableBlock;
import com.isensehostility.departeddelight.table.MemorialTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
//?}

/** Lays the dish on the painted plate, and the keepsake beside it. */
//? if >=1.21.9 {
/*public class MemorialTableRenderer implements BlockEntityRenderer<MemorialTableBlockEntity, MemorialTableRenderer.State> {
    private final ItemModelResolver items;

    public MemorialTableRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState keepsake = new ItemStackRenderState();
        final ItemStackRenderState dish = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MemorialTableBlockEntity table, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, camera, breaking);
        state.facing = table.getBlockState().getValue(MemorialTableBlock.FACING);
        items.updateForTopItem(state.keepsake, table.keepsake(), ItemDisplayContext.FIXED, table.getLevel(), null, 0);
        items.updateForTopItem(state.dish, table.dish(), ItemDisplayContext.FIXED, table.getLevel(), null, 1);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        submit(state.keepsake, state, pose, collector, -0.33F, 0.3F);
        submit(state.dish, state, pose, collector, 0.0F, 0.44F);
    }

    private static void submit(ItemStackRenderState item, State state, PoseStack pose, SubmitNodeCollector collector, float side, float size) {
        if (!item.isEmpty()) {
            pose.pushPose();
            layFlat(pose, state.facing, side, size);
            item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
*///?} else {
public class MemorialTableRenderer implements BlockEntityRenderer<MemorialTableBlockEntity> {
    private final ItemRenderer items;

    public MemorialTableRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(MemorialTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        render(table.keepsake(), table, pose, buffers, light, -0.33F, 0.3F);
        render(table.dish(), table, pose, buffers, light, 0.0F, 0.44F);
    }

    private void render(ItemStack item, MemorialTableBlockEntity table, PoseStack pose, MultiBufferSource buffers, int light, float side, float size) {
        if (!item.isEmpty()) {
            pose.pushPose();
            layFlat(pose, table.getBlockState().getValue(MemorialTableBlock.FACING), side, size);
            items.renderStatic(item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, table.getLevel(), 0);
            pose.popPose();
        }
    }
//?}

    private static void layFlat(PoseStack pose, Direction facing, float side, float size) {
        pose.translate(0.5F, 14.0F / 16.0F + size / 32.0F, 0.5F);
        turn(pose, Axis.YP, -facing.toYRot());
        pose.translate(side, 0.0F, 0.0F);
        turn(pose, Axis.XP, 90.0F);
        turn(pose, Axis.ZP, 180.0F);
        pose.scale(size, size, size);
    }

    private static void turn(PoseStack pose, Axis axis, float degrees) {
        //? if >=26.3 {
        /*pose.rotateDegrees(axis, degrees);
        *///?} else {
        pose.mulPose(axis.rotationDegrees(degrees));
        //?}
    }
}
