package com.isensehostility.departeddelight.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** NBT getters that behave the same before and after the getters became optional. */
public final class Nbt {
    private Nbt() {
    }

    public static String string(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getStringOr(key, "");
        *///?} else {
        return tag.getString(key);
        //?}
    }

    public static int integer(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getIntOr(key, 0);
        *///?} else {
        return tag.getInt(key);
        //?}
    }

    public static long longValue(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getLongOr(key, 0L);
        *///?} else {
        return tag.getLong(key);
        //?}
    }

    public static CompoundTag compound(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        /*return tag.getCompoundOrEmpty(key);
        *///?} else {
        return tag.getCompound(key);
        //?}
    }

    public static List<CompoundTag> compounds(CompoundTag tag, String key) {
        List<CompoundTag> result = new ArrayList<>();
        //? if >=1.21.5 {
        /*ListTag list = tag.getListOrEmpty(key);
        *///?} else {
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        //?}
        for (Tag entry : list) {
            if (entry instanceof CompoundTag compound) {
                result.add(compound);
            }
        }
        return result;
    }

    public static List<String> strings(CompoundTag tag, String key) {
        List<String> result = new ArrayList<>();
        //? if >=1.21.5 {
        /*for (Tag entry : tag.getListOrEmpty(key)) {
            entry.asString().ifPresent(result::add);
        }
        *///?} else {
        for (Tag entry : tag.getList(key, Tag.TAG_STRING)) {
            result.add(entry.getAsString());
        }
        //?}
        return result;
    }

    public static void putStrings(CompoundTag tag, String key, Collection<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        tag.put(key, list);
    }
}
