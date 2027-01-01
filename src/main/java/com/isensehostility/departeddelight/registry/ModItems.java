package com.isensehostility.departeddelight.registry;

import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.item.KeepsakeItem;
import com.isensehostility.departeddelight.item.RecipeJournalItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/** Filled in by {@link ModRegistry}. */
public final class ModItems {
    public static Item MEMORIAL_TABLE;
    public static Item RECIPE_JOURNAL;
    public static Item COLLAR;
    public static Item CAT_BELL;
    public static Item SADDLE_TAG;
    public static Item APRON;
    public static Item LOCKET;
    public static Item HUNGRY_SPIRIT_SPAWN_EGG;

    private ModItems() {
    }

    static Map<String, Item> create() {
        Map<String, Item> items = new LinkedHashMap<>();
        //? if >=1.21.2 {
        /*items.put("memorial_table", MEMORIAL_TABLE = new BlockItem(ModBlocks.MEMORIAL_TABLE, properties("memorial_table").useBlockDescriptionPrefix()));
        *///?} else {
        items.put("memorial_table", MEMORIAL_TABLE = new BlockItem(ModBlocks.MEMORIAL_TABLE, properties("memorial_table")));
        //?}
        items.put("recipe_journal", RECIPE_JOURNAL = new RecipeJournalItem(properties("recipe_journal").stacksTo(1)));
        items.put("collar", COLLAR = keepsake("collar"));
        items.put("cat_bell", CAT_BELL = keepsake("cat_bell"));
        items.put("saddle_tag", SADDLE_TAG = keepsake("saddle_tag"));
        items.put("apron", APRON = keepsake("apron"));
        items.put("locket", LOCKET = keepsake("locket"));
        //? if >=26.4 {
        /*items.put("hungry_spirit_spawn_egg", HUNGRY_SPIRIT_SPAWN_EGG = new SpawnEggItem(properties("hungry_spirit_spawn_egg").spawns(ModEntities.hungrySpirit())));
        *///?} elif >=1.21.5 {
        /*items.put("hungry_spirit_spawn_egg", HUNGRY_SPIRIT_SPAWN_EGG = new SpawnEggItem(properties("hungry_spirit_spawn_egg").spawnEgg(ModEntities.hungrySpirit())));
        *///?} else {
        // White, so that the egg's own texture keeps its colors.
        items.put("hungry_spirit_spawn_egg", HUNGRY_SPIRIT_SPAWN_EGG = new SpawnEggItem(ModEntities.hungrySpirit(), 0xFFFFFF, 0xFFFFFF, properties("hungry_spirit_spawn_egg")));
        //?}
        return items;
    }

    private static Item keepsake(String name) {
        return new KeepsakeItem(properties(name).stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON));
    }

    private static Item.Properties properties(String name) {
        Item.Properties properties = new Item.Properties();
        //? if >=1.21.2
        /*properties.setId(ResourceKey.create(Registries.ITEM, DepartedDelight.id(name)));*/
        return properties;
    }

    static CreativeModeTab createTab() {
        //? if fabric && >=26.1 {
        /*CreativeModeTab.Builder builder = net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder();
        *///?} elif fabric {
        /*CreativeModeTab.Builder builder = net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder();
        *///?} else {
        CreativeModeTab.Builder builder = CreativeModeTab.builder();
        //?}
        return builder.title(Component.translatable("itemGroup.departeddelight"))
                .icon(() -> new ItemStack(MEMORIAL_TABLE))
                .displayItems((parameters, output) -> {
                    output.accept(MEMORIAL_TABLE);
                    output.accept(RECIPE_JOURNAL);
                    output.accept(HUNGRY_SPIRIT_SPAWN_EGG);
                })
                .build();
    }
}
