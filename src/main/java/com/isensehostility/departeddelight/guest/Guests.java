package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.registry.ModTags;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/** Who can become a guest, and what they like to eat. */
public final class Guests {
    /** Chance that a pet's favorite comes from the preferences of its kind rather than any dish. */
    private static final float PREFERENCE_CHANCE = 0.9F;

    private Guests() {
    }

    /** Villagers and tamed pets can be remembered, but not ghosts. */
    public static boolean isGuest(LivingEntity entity) {
        if (Compat.is(entity, ModTags.NO_KEEPSAKE) || Ghosts.isGhost(entity)) {
            return false;
        }
        return entity instanceof Villager || isPet(entity);
    }

    private static boolean isPet(LivingEntity entity) {
        return entity instanceof TamableAnimal pet && pet.isTame()
                || entity instanceof AbstractHorse horse && horse.isTamed();
    }

    /** The guest's notes, with a favorite dish chosen if it had none yet. */
    public static GuestNotes notesWithFavorite(ServerLevel level, LivingEntity guest) {
        GuestNotes notes = GuestNotes.of(guest);
        if (!notes.has(GuestNotes.GUEST)) {
            notes.put(GuestNotes.GUEST, guest.getStringUUID());
        }
        if (Compat.item(notes.get(GuestNotes.FAVORITE)) == null) {
            chooseFavorite(level, notes, Gift.of(guest), guest.getRandom());
        }
        notes.save(guest);
        return notes;
    }

    private static void chooseFavorite(ServerLevel level, GuestNotes notes, Gift gift, RandomSource random) {
        List<Item> options = random.nextFloat() < PREFERENCE_CHANCE
                ? Dishes.favorites(ModTags.item(gift.favoritesTag())) : List.of();
        if (options.isEmpty()) {
            // Choose the type first, so that the many meals do not crowd out drinks and sweets.
            List<FoodType> types = new ArrayList<>(List.of(FoodType.values()));
            while (options.isEmpty() && !types.isEmpty()) {
                options = Dishes.favorites(level, types.remove(random.nextInt(types.size())));
            }
        }
        if (!options.isEmpty()) {
            setFavorite(level, notes, options.get(random.nextInt(options.size())));
        }
    }

    public static void setFavorite(ServerLevel level, GuestNotes notes, Item favorite) {
        FoodType type = Dishes.typeOf(level, new net.minecraft.world.item.ItemStack(favorite));
        notes.put(GuestNotes.FAVORITE, Compat.id(favorite));
        notes.put(GuestNotes.FOOD_TYPE, (type == null ? FoodType.MEALS : type).id());
        notes.remove(GuestNotes.RULED_OUT).remove(GuestNotes.TYPE_KNOWN)
                .remove(GuestNotes.CLUES).remove(GuestNotes.FAVORITE_KNOWN);
    }

    /** The ingredients a player has worked out so far. */
    public static List<Item> knownClues(ServerLevel level, GuestNotes notes) {
        Item favorite = Compat.item(notes.get(GuestNotes.FAVORITE));
        if (favorite == null) {
            return List.of();
        }
        List<Item> ingredients = Dishes.ingredients(level, favorite);
        return ingredients.subList(0, Math.min(notes.count(GuestNotes.CLUES), ingredients.size()));
    }

    /**
     * Notes that a dish of the right type was served and returns the message to show.
     * Each time reveals one more ingredient, and the dish itself once the ingredients run out.
     */
    public static Component revealClue(ServerLevel level, GuestNotes notes, Component guestName) {
        Item favorite = Compat.item(notes.get(GuestNotes.FAVORITE));
        List<Item> ingredients = favorite == null ? List.of() : Dishes.ingredients(level, favorite);
        int clues = notes.count(GuestNotes.CLUES);
        notes.put(GuestNotes.TYPE_KNOWN, true);
        if (clues < ingredients.size()) {
            notes.put(GuestNotes.CLUES, clues + 1);
            return Component.translatable("departeddelight.taste.clue", guestName, notes.foodType().label(),
                    Compat.name(ingredients.get(clues)));
        }
        notes.put(GuestNotes.FAVORITE_KNOWN, true);
        return favorite == null
                ? Component.translatable("departeddelight.taste.right_type", guestName, notes.foodType().label())
                : Component.translatable("departeddelight.taste.revealed", guestName, Compat.name(favorite));
    }

    /** One or two lines that sum up what is known about the favorite dish. */
    public static MutableComponent summary(GuestNotes notes, List<Component> clues) {
        if (notes.has(GuestNotes.FAVORITE_KNOWN)) {
            Item favorite = Compat.item(notes.get(GuestNotes.FAVORITE));
            if (favorite != null) {
                return Component.translatable("departeddelight.known.favorite", Compat.name(favorite));
            }
        }
        if (!clues.isEmpty()) {
            MutableComponent list = Component.empty();
            for (int i = 0; i < clues.size(); i++) {
                list.append(i == 0 ? "" : ", ").append(clues.get(i));
            }
            return Component.translatable("departeddelight.known.clues", notes.foodType().label(), list);
        }
        if (notes.has(GuestNotes.TYPE_KNOWN)) {
            return Component.translatable("departeddelight.known.type", notes.foodType().label());
        }
        MutableComponent ruledOut = Component.empty();
        boolean any = false;
        for (FoodType type : FoodType.values()) {
            if (notes.isRuledOut(type)) {
                ruledOut.append(any ? ", " : "").append(type.label());
                any = true;
            }
        }
        return any ? Component.translatable("departeddelight.known.ruled_out", ruledOut)
                : Component.translatable("departeddelight.known.nothing");
    }
}
