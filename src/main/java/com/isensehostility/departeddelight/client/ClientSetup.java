package com.isensehostility.departeddelight.client;

import com.isensehostility.departeddelight.registry.ModBlocks;
import com.isensehostility.departeddelight.registry.ModEntities;
//? if >=26.4 {
/*import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.table.MemorialTableBlockEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.monster.Vex;
*///?}

/** Connects each loader's client events to this mod's renderers. */
//? if fabric {
/*public final class ClientSetup implements net.fabricmc.api.ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=26.4 {
        /^net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, DepartedDelight.id("hungry_spirit"), (EntityRendererProvider<Vex>) HungrySpiritRenderer::new);
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, DepartedDelight.id("departed_player"), (EntityRendererProvider<DepartedPlayer>) DepartedPlayerRenderer::new);
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, DepartedDelight.id("memorial_table"), (BlockEntityRendererProvider<MemorialTableBlockEntity, MemorialTableRenderer.State>) MemorialTableRenderer::new);
        ^///?} elif >=26.1 {
        /^net.minecraft.client.renderer.entity.EntityRenderers.register(ModEntities.hungrySpirit(), HungrySpiritRenderer::new);
        net.minecraft.client.renderer.entity.EntityRenderers.register(ModEntities.departedPlayer(), DepartedPlayerRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(ModBlocks.MEMORIAL_TABLE_ENTITY, MemorialTableRenderer::new);
        ^///?} else {
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModEntities.hungrySpirit(), HungrySpiritRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModEntities.departedPlayer(), DepartedPlayerRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(ModBlocks.MEMORIAL_TABLE_ENTITY, MemorialTableRenderer::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MEMORIAL_TABLE, net.minecraft.client.renderer.RenderType.cutout());
        //?}
    }
}
*///?} elif neoforge && >=26.4 {
/*public final class ClientSetup {
    private ClientSetup() {
    }

    public static void registerRenderers(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, DepartedDelight.id("hungry_spirit"), () -> (EntityRendererProvider<Vex>) HungrySpiritRenderer::new);
        event.register(ClientRegistries.ENTITY_RENDERER, DepartedDelight.id("departed_player"), () -> (EntityRendererProvider<DepartedPlayer>) DepartedPlayerRenderer::new);
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, DepartedDelight.id("memorial_table"), () -> (BlockEntityRendererProvider<MemorialTableBlockEntity, MemorialTableRenderer.State>) MemorialTableRenderer::new);
    }
}
*///?} elif neoforge {
public final class ClientSetup {
    private ClientSetup() {
    }

    public static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.hungrySpirit(), HungrySpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.departedPlayer(), DepartedPlayerRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.MEMORIAL_TABLE_ENTITY, MemorialTableRenderer::new);
    }
}
//?} else {
/*public final class ClientSetup {
    private ClientSetup() {
    }

    public static void registerRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.hungrySpirit(), HungrySpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.departedPlayer(), DepartedPlayerRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.MEMORIAL_TABLE_ENTITY, MemorialTableRenderer::new);
    }
}
*///?}
