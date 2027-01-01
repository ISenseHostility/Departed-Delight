package com.isensehostility.departeddelight.item;

import com.isensehostility.departeddelight.client.JournalScreens;
import com.isensehostility.departeddelight.guest.GuestNotes;
import com.isensehostility.departeddelight.guest.Guests;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Nbt;
import com.isensehostility.departeddelight.util.StackData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if <1.21.2
import net.minecraft.world.InteractionResultHolder;

import java.util.ArrayList;
import java.util.List;

/** Keeps a page for every guest whose taste you have tested while carrying it. */
public class RecipeJournalItem extends Item {
    private static final String GUESTS = "Guests";
    private static final String NAME = "Name";
    private static final String NAME_KEY = "NameKey";
    private static final String CLUES = "Clues";
    private static final int MAX_GUESTS = 64;

    public RecipeJournalItem(Properties properties) {
        super(properties);
    }

    //? if >=1.21.2 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        open(level, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        open(level, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    //?}

    private static void open(Level level, ItemStack stack) {
        if (level.isClientSide()) {
            JournalScreens.open(pages(stack));
        }
    }

    /** Writes down what is known about a guest in the first journal the player carries. */
    public static void record(ServerPlayer player, Component name, GuestNotes notes, List<Item> clues) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof RecipeJournalItem) {
                write(stack, name, notes, clues);
                inventory.setChanged();
                return;
            }
        }
    }

    private static void write(ItemStack stack, Component name, GuestNotes notes, List<Item> clues) {
        CompoundTag page = new CompoundTag();
        if (name.getContents() instanceof TranslatableContents translatable) {
            page.putString(NAME_KEY, translatable.getKey());
        } else {
            page.putString(NAME, name.getString());
        }
        Nbt.putStrings(page, CLUES, clues.stream().map(Compat::id).toList());
        notes.save(page);

        CompoundTag data = StackData.read(stack);
        ListTag pages = new ListTag();
        // Newest first.
        pages.add(page);
        for (CompoundTag old : Nbt.compounds(data, GUESTS)) {
            boolean sameGuest = GuestNotes.of(old).get(GuestNotes.GUEST).equals(notes.get(GuestNotes.GUEST));
            if (!sameGuest && pages.size() < MAX_GUESTS) {
                pages.add(old);
            }
        }
        data.put(GUESTS, pages);
        StackData.write(stack, data);
    }

    private static List<Component> pages(ItemStack stack) {
        List<Component> pages = new ArrayList<>();
        pages.add(Component.empty()
                .append(Component.translatable("item.departeddelight.recipe_journal").withStyle(ChatFormatting.BOLD))
                .append("\n\n").append(Component.translatable("departeddelight.journal.intro")));
        pages.add(Component.translatable("departeddelight.journal.table"));
        for (CompoundTag page : Nbt.compounds(StackData.read(stack), GUESTS)) {
            GuestNotes notes = GuestNotes.of(page);
            String key = Nbt.string(page, NAME_KEY);
            MutableComponent name = key.isEmpty() ? Component.literal(Nbt.string(page, NAME)) : Component.translatable(key);
            List<Component> clues = new ArrayList<>();
            for (String id : Nbt.strings(page, CLUES)) {
                Item item = Compat.item(id);
                if (item != null) {
                    clues.add(Compat.name(item));
                }
            }
            pages.add(Component.empty().append(name.withStyle(ChatFormatting.BOLD))
                    .append("\n\n").append(Guests.summary(notes, clues)));
        }
        return pages;
    }
}
