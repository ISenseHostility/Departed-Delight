package com.isensehostility.departeddelight.registry;

import com.isensehostility.departeddelight.table.MemorialTableBlock;
import com.isensehostility.departeddelight.table.MemorialTableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Filled in by {@link ModRegistry}. */
public final class ModBlocks {
    public static MemorialTableBlock MEMORIAL_TABLE;
    public static BlockEntityType<MemorialTableBlockEntity> MEMORIAL_TABLE_ENTITY;

    private ModBlocks() {
    }

    static MemorialTableBlock createMemorialTable() {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                .strength(2.0F).noOcclusion().ignitedByLava();
        //? if >=26.4 {
        /*properties.sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOD);
        *///?} else {
        properties.sound(net.minecraft.world.level.block.SoundType.WOOD);
        //?}
        //? if >=1.21.2
        /*properties.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, com.isensehostility.departeddelight.DepartedDelight.id("memorial_table")));*/
        return new MemorialTableBlock(properties);
    }

    static BlockEntityType<MemorialTableBlockEntity> createMemorialTableEntity() {
        //? if >=1.21.2 && fabric {
        /*return net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(MemorialTableBlockEntity::new, MEMORIAL_TABLE).build();
        *///?} elif >=1.21.2 {
        /*return new BlockEntityType<>(MemorialTableBlockEntity::new, MEMORIAL_TABLE);
        *///?} else {
        return BlockEntityType.Builder.of(MemorialTableBlockEntity::new, MEMORIAL_TABLE).build(null);
        //?}
    }
}
