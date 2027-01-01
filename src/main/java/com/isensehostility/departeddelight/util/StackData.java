package com.isensehostility.departeddelight.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
//?}

/** Reads and writes this mod's data on an item stack. */
public final class StackData {
    private static final String KEY = "DepartedDelight";

    private StackData() {
    }

    /** A copy of the data, empty if there is none. */
    public static CompoundTag read(ItemStack stack) {
        //? if >=1.21 {
        return Nbt.compound(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(), KEY);
        //?} else {
        /*CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.getCompound(KEY).copy();
        *///?}
    }

    public static void write(ItemStack stack, CompoundTag data) {
        //? if >=1.21 {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(KEY, data));
        //?} else {
        /*stack.getOrCreateTag().put(KEY, data);
        *///?}
    }
}
