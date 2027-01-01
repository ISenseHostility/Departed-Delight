package com.isensehostility.departeddelight.registry;

import com.isensehostility.departeddelight.DepartedDelight;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.BiConsumer;

/** Creates all content, one registry at a time. Each loader decides when, and how it is stored. */
public final class ModRegistry {
    /** The order matters: items need blocks, and the block entity and tab need both. */
    public static final List<ResourceKey<? extends Registry<?>>> ORDER = List.of(
            Registries.BLOCK, Registries.ITEM, Registries.ENTITY_TYPE, Registries.BLOCK_ENTITY_TYPE, Registries.CREATIVE_MODE_TAB);

    private ModRegistry() {
    }

    public static void create(ResourceKey<?> registry, BiConsumer<ResourceLocation, Object> output) {
        if (registry.equals(Registries.BLOCK)) {
            output.accept(DepartedDelight.id("memorial_table"), ModBlocks.MEMORIAL_TABLE = ModBlocks.createMemorialTable());
        } else if (registry.equals(Registries.ITEM)) {
            ModItems.create().forEach((name, item) -> output.accept(DepartedDelight.id(name), item));
        } else if (registry.equals(Registries.ENTITY_TYPE)) {
            output.accept(DepartedDelight.id("hungry_spirit"), ModEntities.hungrySpirit());
            output.accept(DepartedDelight.id("departed_player"), ModEntities.departedPlayer());
        } else if (registry.equals(Registries.BLOCK_ENTITY_TYPE)) {
            output.accept(DepartedDelight.id("memorial_table"), ModBlocks.MEMORIAL_TABLE_ENTITY = ModBlocks.createMemorialTableEntity());
        } else if (registry.equals(Registries.CREATIVE_MODE_TAB)) {
            output.accept(DepartedDelight.id("main"), ModItems.createTab());
        }
    }
}
