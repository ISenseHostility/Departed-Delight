package com.isensehostility.departeddelight.util;

import com.isensehostility.departeddelight.DepartedDelight;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
//? if >=1.21 {
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.crafting.RecipeHolder;
//?} else {
/*import net.minecraft.advancements.Advancement;
*///?}

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The few vanilla calls whose shape changed between the supported Minecraft versions. */
public final class Compat {
    private static final String DATA_VERSION = "DataVersion";

    private Compat() {
    }

    // --- Registries -------------------------------------------------------

    /** The item with this id, or null. */
    public static Item item(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return null;
        }
        //? if >=1.21.2 {
        /*Item item = BuiltInRegistries.ITEM.getValue(location);
        *///?} else {
        Item item = BuiltInRegistries.ITEM.get(location);
        //?}
        return item == Items.AIR ? null : item;
    }

    public static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static Component name(ItemLike item) {
        return new ItemStack(item).getHoverName();
    }

    /** Gives the effect again once it has run out. Refreshing it earlier would keep regeneration from ever healing. */
    public static void keepEffect(LivingEntity entity, String id, int seconds) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        //? if >=1.21.2 {
        /*Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.get(location).orElse(null);
        *///?} elif >=1.21 {
        Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(location).orElse(null);
        //?} else {
        /*MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(location);
        *///?}
        if (effect != null && !entity.hasEffect(effect)) {
            entity.addEffect(new MobEffectInstance(effect, seconds * 20, 0, true, true));
        }
    }

    // --- Entities ---------------------------------------------------------

    public static Set<String> tags(Entity entity) {
        //? if >=26.1 {
        /*return entity.entityTags();
        *///?} else {
        return entity.getTags();
        //?}
    }

    public static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType()).is(tag);
    }

    /** Whether somebody tamed this creature, as opposed to it being tame by nature like a camel. */
    public static boolean hasOwner(Entity entity) {
        //? if >=1.21.5 {
        /*return entity instanceof OwnableEntity pet && pet.getOwnerReference() != null;
        *///?} else {
        return entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
        //?}
    }

    public static void makeInvulnerable(Entity entity) {
        //? if >=26.3 {
        /*entity.setPermanentlyInvulnerable(true);
        *///?} else {
        entity.setInvulnerable(true);
        //?}
    }

    public static CompoundTag save(Entity entity) {
        //? if >=1.21.6 {
        /*net.minecraft.world.level.storage.TagValueOutput output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
        *///?} else {
        return entity.saveWithoutId(new CompoundTag());
        //?}
    }

    /** Notes which Minecraft version the data belongs to, so that it can be updated later. */
    public static void stampVersion(CompoundTag tag) {
        tag.putInt(DATA_VERSION, currentDataVersion());
    }

    private static int currentDataVersion() {
        //? if >=1.21.6 {
        /*return SharedConstants.getCurrentVersion().dataVersion().version();
        *///?} else {
        return SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        //?}
    }

    /** Creates an entity from saved data that includes its "id". Returns null if that fails. */
    public static Entity load(CompoundTag tag, ServerLevel level) {
        try {
            return create(upgrade(tag), level);
        } catch (RuntimeException e) {
            // Most likely a creature from another mod that expects data we do not keep. Never worth a crash.
            DepartedDelight.LOGGER.error("Could not bring back {}", Nbt.string(tag, "id"), e);
            return null;
        }
    }

    /** Data inside items is not updated with the world, so keepsakes from older Minecraft versions are updated here. */
    private static CompoundTag upgrade(CompoundTag tag) {
        int version = Nbt.integer(tag, DATA_VERSION);
        if (version <= 0 || version >= currentDataVersion()) {
            return tag;
        }
        return (CompoundTag) DataFixers.getDataFixer()
                .update(References.ENTITY, new Dynamic<>(NbtOps.INSTANCE, tag), version, currentDataVersion()).getValue();
    }

    private static Entity create(CompoundTag tag, ServerLevel level) {
        //? if >=26.3 {
        /*return EntityType.create(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag), level,
                new net.minecraft.world.entity.EntitySpawnRequest(net.minecraft.world.entity.EntitySpawnReason.EVENT, true)).orElse(null);
        *///?} elif >=1.21.6 {
        /*return EntityType.create(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag), level,
                net.minecraft.world.entity.EntitySpawnReason.EVENT).orElse(null);
        *///?} else {
        return EntityType.create(tag, level).orElse(null);
        //?}
    }

    public static void moveTo(Entity entity, double x, double y, double z, float yRot) {
        //? if >=1.21.5 {
        /*entity.snapTo(x, y, z, yRot, 0.0F);
        *///?} else {
        entity.moveTo(x, y, z, yRot, 0.0F);
        //?}
    }

    public static ItemEntity drop(Entity entity, ItemStack stack) {
        ItemEntity item = new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), stack);
        item.setDefaultPickUpDelay();
        entity.level().addFreshEntity(item);
        return item;
    }

    // --- Players ----------------------------------------------------------

    public static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            drop(player, stack);
        }
    }

    public static boolean onCooldown(Player player, ItemStack stack) {
        //? if >=1.21.2 {
        /*return player.getCooldowns().isOnCooldown(stack);
        *///?} else {
        return player.getCooldowns().isOnCooldown(stack.getItem());
        //?}
    }

    public static void startCooldown(Player player, ItemStack stack, int ticks) {
        //? if >=1.21.2 {
        /*player.getCooldowns().addCooldown(stack, ticks);
        *///?} else {
        player.getCooldowns().addCooldown(stack.getItem(), ticks);
        //?}
    }

    public static void actionBar(Player player, Component message) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }

    public static boolean keepsItems(ServerLevel level) {
        //? if >=1.21.11 {
        /*return level.getGameRules().get(GameRules.KEEP_INVENTORY);
        *///?} else {
        return level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        //?}
    }

    public static boolean mobsMayGrief(ServerLevel level) {
        //? if >=1.21.11 {
        /*return level.getGameRules().get(GameRules.MOB_GRIEFING);
        *///?} else {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        //?}
    }

    /** Completes one of this mod's code-triggered advancements. */
    public static void award(ServerPlayer player, String name) {
        //? if >=1.21 {
        AdvancementHolder advancement = player.level().getServer().getAdvancements().get(DepartedDelight.id(name));
        //?} else {
        /*Advancement advancement = player.server.getAdvancements().getAdvancement(DepartedDelight.id(name));
        *///?}
        if (advancement != null) {
            player.getAdvancements().award(advancement, "done");
        }
    }

    // --- Food and recipes -------------------------------------------------

    public static boolean isFood(ItemStack stack) {
        //? if >=1.21 {
        return stack.has(DataComponents.FOOD);
        //?} else {
        /*return stack.isEdible();
        *///?}
    }

    /** What is left after eating the stack, such as a bowl. Empty if nothing. */
    public static ItemStack remainder(ItemStack stack) {
        // Vanilla stews only give their bowl back when eaten, not when crafted with, so that comes first.
        //? if >=26.1 {
        /*net.minecraft.world.item.component.UseRemainder eaten = stack.get(DataComponents.USE_REMAINDER);
        if (eaten != null) {
            return eaten.convertInto().create();
        }
        net.minecraft.world.item.ItemStackTemplate template = stack.getItem().getCraftingRemainder();
        return template == null ? ItemStack.EMPTY : template.create();
        *///?} else {
        //? if >=1.21 {
        net.minecraft.world.food.FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null && food.usingConvertsTo().isPresent()) {
            return food.usingConvertsTo().get().copy();
        }
        //?} else {
        /*if (stack.getItem() instanceof net.minecraft.world.item.BowlFoodItem || stack.getItem() instanceof net.minecraft.world.item.SuspiciousStewItem) {
            return new ItemStack(Items.BOWL);
        }
        *///?}
        Item item = stack.getItem().getCraftingRemainingItem();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
        //?}
    }

    public static List<Recipe<?>> recipes(ServerLevel level) {
        //? if >=1.21 {
        List<Recipe<?>> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            recipes.add(holder.value());
        }
        return recipes;
        //?} else {
        /*return new ArrayList<>(level.getServer().getRecipeManager().getRecipes());
        *///?}
    }

    public static String typeId(Recipe<?> recipe) {
        ResourceLocation id = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        return id == null ? "" : id.toString();
    }

    public static ItemStack result(Recipe<?> recipe, ServerLevel level) {
        //? if >=1.21.2 {
        /*List<net.minecraft.world.item.crafting.display.RecipeDisplay> displays = recipe.display();
        return displays.isEmpty() ? ItemStack.EMPTY : displays.get(0).result().resolveForFirstStack(
                net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level));
        *///?} else {
        return recipe.getResultItem(level.registryAccess());
        //?}
    }

    /** One example item for each ingredient of the recipe. */
    public static List<Item> ingredients(Recipe<?> recipe) {
        List<Item> items = new ArrayList<>();
        //? if >=1.21.2 {
        /*for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
            ingredient.items().findFirst().ifPresent(holder -> items.add(holder.value()));
        }
        *///?} else {
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length > 0) {
                items.add(options[0].getItem());
            }
        }
        //?}
        return items;
    }

    // --- World ------------------------------------------------------------

    /** The closest position that passes the test, or null. */
    public static BlockPos nearest(BlockPos center, int reach, int height, Predicate<BlockPos> test) {
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -height, -reach), center.offset(reach, height, reach))) {
            if ((best == null || pos.distSqr(center) < best.distSqr(center)) && test.test(pos)) {
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Whether this is a loot chest that nobody has opened. Looking inside would already generate its loot. */
    public static boolean isUnopenedLoot(BlockEntity container) {
        //? if >=1.21 {
        return container instanceof RandomizableContainer chest && chest.getLootTable() != null;
        //?} else {
        /*return container.saveWithoutMetadata().contains("LootTable");
        *///?}
    }

    /** What breaking this block by hand would drop. */
    public static List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state) {
        //? if >=26.4 {
        /*return Block.getDrops(state, level, pos, null, null, ItemStack.EMPTY);
        *///?} else {
        return Block.getDrops(state, level, pos, null);
        //?}
    }

    /** Works like bone meal. Returns false if the plant cannot grow. */
    public static boolean grow(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof BonemealableBlock plant)) {
            return false;
        }
        //? if >=26.3 {
        /*boolean canGrow = plant.isValidBonemealTarget(level, pos, state, net.minecraft.world.level.block.BonemealSource.MOB);
        *///?} elif >=1.21 {
        boolean canGrow = plant.isValidBonemealTarget(level, pos, state);
        //?} else {
        /*boolean canGrow = plant.isValidBonemealTarget(level, pos, state, false);
        *///?}
        if (canGrow) {
            //? if >=26.3 {
            /*plant.performBonemeal(level, level.getRandom(), pos, state, net.minecraft.world.level.block.BonemealSource.MOB);
            *///?} else {
            plant.performBonemeal(level, level.getRandom(), pos, state);
            //?}
        }
        return canGrow;
    }

    // --- Loot -------------------------------------------------------------

    public static List<ItemStack> rollGift(ServerLevel level, LivingEntity giver, String table) {
        //? if >=1.21 {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, DepartedDelight.id(table));
        LootTable loot = level.getServer().reloadableRegistries().getLootTable(key);
        //?} else {
        /*LootTable loot = level.getServer().getLootData().getLootTable(DepartedDelight.id(table));
        *///?}
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, giver.position())
                .withParameter(LootContextParams.THIS_ENTITY, giver)
                .create(LootContextParamSets.GIFT);
        return loot.getRandomItems(params);
    }

    public static void popResource(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!stack.isEmpty()) {
            Block.popResource(level, pos, stack);
        }
    }
}
