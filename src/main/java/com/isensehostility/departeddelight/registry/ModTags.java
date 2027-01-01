package com.isensehostility.departeddelight.registry;

import com.isensehostility.departeddelight.DepartedDelight;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Everything modpack makers can change with a datapack. */
public final class ModTags {
    /** Dishes that guests never pick as a favorite. */
    public static final TagKey<Item> NEVER_FAVORITE = item("never_favorite");
    /** Ingredients too plain to be a useful clue, such as bowls. */
    public static final TagKey<Item> BORING_CLUES = item("boring_clues");
    /** Food that hungry spirits leave alone. */
    public static final TagKey<Item> NEVER_STOLEN = item("never_stolen");

    /** Containers that hungry spirits cannot open. */
    public static final TagKey<Block> SPIRIT_PROOF = block("spirit_proof");
    /** Blocks that serve a whole table of ghosts on a full moon. */
    public static final TagKey<Block> FEASTS = block("feasts");
    /** Feasts that leave nothing behind when the last serving is gone. */
    public static final TagKey<Block> FEASTS_WITHOUT_LEFTOVERS = block("feasts_without_leftovers");

    /** Tamed creatures that protect you after death. */
    public static final TagKey<EntityType<?>> GUARDS = entity("guards");
    /** Tamed creatures that keep creepers and phantoms away after death. */
    public static final TagKey<EntityType<?>> WARDS = entity("wards");
    /** Tamed creatures you can ride after death. */
    public static final TagKey<EntityType<?>> MOUNTS = entity("mounts");
    /** Creatures that never leave a keepsake. */
    public static final TagKey<EntityType<?>> NO_KEEPSAKE = entity("no_keepsake");

    private ModTags() {
    }

    public static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, DepartedDelight.id(path));
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, DepartedDelight.id(path));
    }

    private static TagKey<EntityType<?>> entity(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, DepartedDelight.id(path));
    }
}
