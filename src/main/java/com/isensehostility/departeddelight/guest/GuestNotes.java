package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Nbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Small notes kept on a creature, such as its favorite dish.
 * They are stored as vanilla entity tags ("departeddelight.favorite=minecraft:cookie"), so they are saved
 * with the creature, follow it into its keepsake, and can be edited with commands.
 */
public final class GuestNotes {
    public static final String GUEST = "guest";
    public static final String FAVORITE = "favorite";
    public static final String FOOD_TYPE = "food_type";
    public static final String FED = "fed";
    public static final String RULED_OUT = "ruled_out";
    public static final String TYPE_KNOWN = "type_known";
    public static final String CLUES = "clues";
    public static final String FAVORITE_KNOWN = "favorite_known";
    public static final String LEAVES_AT = "leaves_at";
    public static final String GIFT = "gift";
    public static final String TABLE = "table";

    private static final String PREFIX = DepartedDelight.MOD_ID + ".";
    /** The list vanilla saves entity tags under. */
    private static final String ENTITY_TAGS = "Tags";

    private final Map<String, String> values = new TreeMap<>();

    public static GuestNotes of(Entity entity) {
        return parse(Compat.tags(entity));
    }

    /** Reads the notes from saved entity data. */
    public static GuestNotes of(CompoundTag entityData) {
        return parse(Nbt.strings(entityData, ENTITY_TAGS));
    }

    private static GuestNotes parse(Collection<String> tags) {
        GuestNotes notes = new GuestNotes();
        for (String tag : tags) {
            int split = tag.indexOf('=');
            if (tag.startsWith(PREFIX) && split > 0) {
                notes.values.put(tag.substring(PREFIX.length(), split), tag.substring(split + 1));
            }
        }
        return notes;
    }

    public void save(Entity entity) {
        for (String tag : new ArrayList<>(Compat.tags(entity))) {
            if (tag.startsWith(PREFIX)) {
                entity.removeTag(tag);
            }
        }
        values.forEach((key, value) -> entity.addTag(PREFIX + key + "=" + value));
    }

    /** Writes the notes into saved entity data. */
    public void save(CompoundTag entityData) {
        List<String> tags = new ArrayList<>();
        for (String tag : Nbt.strings(entityData, ENTITY_TAGS)) {
            if (!tag.startsWith(PREFIX)) {
                tags.add(tag);
            }
        }
        values.forEach((key, value) -> tags.add(PREFIX + key + "=" + value));
        Nbt.putStrings(entityData, ENTITY_TAGS, tags);
    }

    public String get(String key) {
        return values.getOrDefault(key, "");
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public int count(String key) {
        return (int) number(key);
    }

    public long number(String key) {
        try {
            return Long.parseLong(get(key));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public GuestNotes put(String key, Object value) {
        values.put(key, String.valueOf(value));
        return this;
    }

    public GuestNotes remove(String key) {
        values.remove(key);
        return this;
    }

    public FoodType foodType() {
        for (FoodType type : FoodType.values()) {
            if (type.id().equals(get(FOOD_TYPE))) {
                return type;
            }
        }
        return FoodType.MEALS;
    }

    public boolean isRuledOut(FoodType type) {
        return List.of(get(RULED_OUT).split(",")).contains(type.id());
    }

    public void ruleOut(FoodType type) {
        if (!isRuledOut(type)) {
            put(RULED_OUT, has(RULED_OUT) ? get(RULED_OUT) + "," + type.id() : type.id());
        }
    }
}
