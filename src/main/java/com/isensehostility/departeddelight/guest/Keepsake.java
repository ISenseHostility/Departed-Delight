package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.item.KeepsakeItem;
import com.isensehostility.departeddelight.registry.ModItems;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Nbt;
import com.isensehostility.departeddelight.util.StackData;
import com.isensehostility.departeddelight.util.Times;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** The memory of one guest, stored on a keepsake item. */
public final class Keepsake {
    private static final String NAME = "Name";
    private static final String NAME_KEY = "NameKey";
    private static final String ENTITY = "Entity";
    private static final String REST_UNTIL = "RestUntil";
    private static final String LOST_EXPERIENCE = "LostExperience";

    /** Saved data that belongs to the body, not the memory: position, injuries, moods, and every carried item. */
    private static final List<String> FORGOTTEN = List.of(
            "Pos", "Motion", "Rotation", "UUID", "FallDistance", "fall_distance", "Fire", "Air", "OnGround", "Passengers",
            "PortalCooldown", "Invulnerable", "Leash", "leash", "HandItems", "ArmorItems", "HandDropChances",
            "ArmorDropChances", "equipment", "drop_chances", "body_armor_item", "body_armor_drop_chance", "SaddleItem",
            "ArmorItem", "DecorItem", "Items", "ChestedHorse", "Inventory", "Brain", "Gossips", "DeathTime", "HurtTime",
            "HurtByTimestamp", "last_hurt_by_mob", "ticks_since_last_hurt_by_mob", "Health", "AbsorptionAmount",
            "ActiveEffects", "active_effects", "AngryAt", "angry_at", "AngerTime", "anger_end_time", "Sitting", "InLove",
            "LoveCause", "SleepingX", "SleepingY", "SleepingZ", "sleeping_pos", "home_pos", "home_radius", "NoAI",
            "EatingHaystack", "Bred");

    private final ItemStack stack;
    private final CompoundTag data;

    private Keepsake(ItemStack stack, CompoundTag data) {
        this.stack = stack;
        this.data = data;
    }

    /** Reads a keepsake. Returns null for items without a memory, such as those from the creative menu. */
    public static Keepsake read(ItemStack stack) {
        if (!(stack.getItem() instanceof KeepsakeItem)) {
            return null;
        }
        CompoundTag data = StackData.read(stack);
        return data.contains(ENTITY) ? new Keepsake(stack, data) : null;
    }

    /** Creates the keepsake of a pet or villager that just died. Empty if nobody would remember it. */
    public static ItemStack of(ServerLevel level, LivingEntity guest) {
        if (!Guests.isGuest(guest)) {
            return ItemStack.EMPTY;
        }
        GuestNotes notes = GuestNotes.of(guest);
        if (guest instanceof Villager && ModConfig.get().villagersNeedFeeding && !notes.has(GuestNotes.FED)) {
            return ItemStack.EMPTY;
        }
        // Camels and the like are tame by nature, so they need a name or a meal to count as somebody's pet.
        boolean somebodysPet = guest instanceof Villager || Compat.hasOwner(guest) || guest.hasCustomName() || notes.has(GuestNotes.FED);
        if (!somebodysPet) {
            return ItemStack.EMPTY;
        }
        Guests.notesWithFavorite(level, guest);

        CompoundTag entity = Compat.save(guest);
        FORGOTTEN.forEach(entity::remove);
        entity.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(guest.getType()).toString());
        Compat.stampVersion(entity);

        ItemStack stack = new ItemStack(itemFor(Gift.of(guest)));
        CompoundTag data = new CompoundTag();
        data.put(ENTITY, entity);
        putName(data, guest.getName());
        StackData.write(stack, data);
        return stack;
    }

    /** Creates the locket of a player who just died. Empty if they lost too little to come back for. */
    public static ItemStack ofPlayer(ServerLevel level, ServerPlayer player) {
        int lost = Experience.lostOnDeath(player);
        if (!ModConfig.get().playerKeepsakes || Compat.keepsItems(level) || lost < ModConfig.get().minimumLostExperience) {
            return ItemStack.EMPTY;
        }
        GuestNotes notes = new GuestNotes();
        notes.put(GuestNotes.GUEST, player.getStringUUID());
        Item favorite = mostEaten(player);
        if (favorite == null) {
            List<Item> meals = Dishes.favorites(level, FoodType.MEALS);
            favorite = meals.isEmpty() ? net.minecraft.world.item.Items.BREAD : meals.get(player.getRandom().nextInt(meals.size()));
        }
        Guests.setFavorite(level, notes, favorite);
        // You know your own favorite food.
        notes.put(GuestNotes.FAVORITE_KNOWN, true);

        CompoundTag entity = new CompoundTag();
        entity.putString("id", "departeddelight:departed_player");
        notes.save(entity);

        ItemStack stack = new ItemStack(ModItems.LOCKET);
        CompoundTag data = new CompoundTag();
        data.put(ENTITY, entity);
        data.putString(NAME, player.getName().getString());
        data.putInt(LOST_EXPERIENCE, lost);
        StackData.write(stack, data);
        return stack;
    }

    private static Item mostEaten(ServerPlayer player) {
        Item best = null;
        int most = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (Stats.ITEM_USED.contains(item) && Compat.isFood(new ItemStack(item))) {
                int eaten = player.getStats().getValue(Stats.ITEM_USED.get(item));
                if (eaten > most) {
                    most = eaten;
                    best = item;
                }
            }
        }
        return best;
    }

    private static Item itemFor(Gift gift) {
        return switch (gift) {
            case WARD -> ModItems.CAT_BELL;
            case MOUNT -> ModItems.SADDLE_TAG;
            case FARM, TRADE -> ModItems.APRON;
            case EXPERIENCE -> ModItems.LOCKET;
            default -> ModItems.COLLAR;
        };
    }

    /** Unnamed creatures keep a translatable name, so every player reads it in their own language. */
    private static void putName(CompoundTag data, Component name) {
        if (name.getContents() instanceof TranslatableContents translatable) {
            data.putString(NAME_KEY, translatable.getKey());
        } else {
            data.putString(NAME, name.getString());
        }
    }

    public Component name() {
        String key = Nbt.string(data, NAME_KEY);
        return key.isEmpty() ? Component.literal(Nbt.string(data, NAME)) : Component.translatable(key);
    }

    /** The saved creature, ready to be loaded as a ghost. */
    public CompoundTag entity() {
        return Nbt.compound(data, ENTITY).copy();
    }

    public GuestNotes notes() {
        return GuestNotes.of(Nbt.compound(data, ENTITY));
    }

    public void saveNotes(GuestNotes notes) {
        CompoundTag entity = Nbt.compound(data, ENTITY);
        notes.save(entity);
        data.put(ENTITY, entity);
        StackData.write(stack, data);
    }

    public boolean isPlayer() {
        return lostExperience() > 0;
    }

    public int lostExperience() {
        return Nbt.integer(data, LOST_EXPERIENCE);
    }

    /** Nights left until this guest can visit again, or 0. */
    public int nightsToRest(Level level) {
        long nights = Nbt.longValue(data, REST_UNTIL) - Times.today(level);
        // If the clock was turned back, do not keep the guest waiting for months.
        return nights > ModConfig.get().restNights ? 0 : (int) Math.max(0, nights);
    }

    public void rest(Level level, int nights) {
        data.putLong(REST_UNTIL, Times.today(level) + nights);
        StackData.write(stack, data);
    }
}
