package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.registry.ModTags;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** The broad kind of food a guest is in the mood for. Mirrors Farmer's Delight's own food tags. */
public enum FoodType {
    MEALS("meals"),
    SNACKS("snacks"),
    DRINKS("drinks"),
    SWEETS("sweets");

    private final String name;
    private final TagKey<Item> tag;

    FoodType(String name) {
        this.name = name;
        this.tag = ModTags.item("dishes/" + name);
    }

    public String id() {
        return name;
    }

    public TagKey<Item> tag() {
        return tag;
    }

    public MutableComponent label() {
        return Component.translatable("departeddelight.food_type." + name);
    }
}
