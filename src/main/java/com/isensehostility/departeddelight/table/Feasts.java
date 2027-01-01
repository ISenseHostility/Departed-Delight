package com.isensehostility.departeddelight.table;

import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.registry.ModTags;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/** Looks around the table for candles, and for a feast to share on a full moon. */
final class Feasts {
    private static final int CANDLE_RADIUS = 3;

    private Feasts() {
    }

    static int litCandles(ServerLevel level, BlockPos table) {
        int candles = 0;
        for (BlockPos pos : BlockPos.betweenClosed(table.offset(-CANDLE_RADIUS, -1, -CANDLE_RADIUS), table.offset(CANDLE_RADIUS, 2, CANDLE_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.CANDLES) && state.hasProperty(BlockStateProperties.LIT) && state.hasProperty(BlockStateProperties.CANDLES)
                    && state.getValue(BlockStateProperties.LIT)) {
                candles += state.getValue(BlockStateProperties.CANDLES);
            }
        }
        return candles;
    }

    static boolean anyLeft(ServerLevel level, BlockPos table) {
        return findServing(level, table) != null;
    }

    private static BlockPos findServing(ServerLevel level, BlockPos table) {
        return Compat.nearest(table, ModConfig.get().feastRadius, 2, pos -> hasServing(level.getBlockState(pos)));
    }

    /** Eats one serving of the nearest feast. Returns false if there is none left. */
    static boolean takeServing(ServerLevel level, BlockPos table) {
        BlockPos pos = findServing(level, table);
        if (pos == null) {
            return false;
        }
        eat(level, pos, level.getBlockState(pos));
        level.playSound(null, pos, SoundEvents.FOX_EAT, SoundSource.BLOCKS, 0.8F, 0.8F);
        return true;
    }

    /** Farmer's Delight feasts count servings down. Cakes and pies count bites up. */
    private static boolean hasServing(BlockState state) {
        if (!state.is(ModTags.FEASTS)) {
            return false;
        }
        IntegerProperty servings = property(state, "servings");
        return servings != null ? state.getValue(servings) > 0 : property(state, "bites") != null;
    }

    private static void eat(ServerLevel level, BlockPos pos, BlockState state) {
        IntegerProperty servings = property(state, "servings");
        IntegerProperty bites = property(state, "bites");
        BlockState left;
        if (servings != null) {
            int remaining = state.getValue(servings) - 1;
            left = remaining == 0 && state.is(ModTags.FEASTS_WITHOUT_LEFTOVERS) ? null : state.setValue(servings, remaining);
        } else {
            int eaten = state.getValue(bites) + 1;
            left = bites.getPossibleValues().contains(eaten) ? state.setValue(bites, eaten) : null;
        }
        if (left == null) {
            level.removeBlock(pos, false);
        } else {
            level.setBlock(pos, left, Block.UPDATE_ALL);
        }
    }

    private static IntegerProperty property(BlockState state, String name) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty number && property.getName().equals(name)) {
                return number;
            }
        }
        return null;
    }
}
