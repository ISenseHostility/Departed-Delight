package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.item.RecipeJournalItem;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Sneak and offer a dish to a pet or villager to find out what it likes. */
public final class Tasting {
    private static final int COOLDOWN_TICKS = 20;

    private Tasting() {
    }

    /** Returns true if the interaction was a tasting and nothing else should happen. */
    public static boolean offer(Player player, Entity target, InteractionHand hand) {
        ItemStack dish = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || player.isSpectator() || !target.isAlive()
                || !(target instanceof LivingEntity guest) || !Guests.isGuest(guest)) {
            return false;
        }
        FoodType type = Dishes.typeOf(player.level(), dish);
        if (type == null) {
            return false;
        }
        if (player instanceof ServerPlayer server && player.level() instanceof ServerLevel level && !Compat.onCooldown(player, dish)) {
            taste(level, server, guest, dish, type);
        }
        return true;
    }

    private static void taste(ServerLevel level, ServerPlayer player, LivingEntity guest, ItemStack dish, FoodType type) {
        GuestNotes notes = Guests.notesWithFavorite(level, guest);
        notes.put(GuestNotes.FED, true);

        Component message;
        ParticleOptions reaction;
        if (Compat.id(dish.getItem()).equals(notes.get(GuestNotes.FAVORITE))) {
            notes.put(GuestNotes.TYPE_KNOWN, true).put(GuestNotes.FAVORITE_KNOWN, true);
            message = Component.translatable("departeddelight.taste.favorite", guest.getName(), dish.getHoverName());
            reaction = ParticleTypes.HEART;
            Compat.award(player, "favorite_dish");
        } else if (type == notes.foodType()) {
            message = Guests.revealClue(level, notes, guest.getName());
            reaction = ParticleTypes.HAPPY_VILLAGER;
        } else {
            notes.ruleOut(type);
            message = Component.translatable("departeddelight.taste.wrong_type", guest.getName(), type.label());
            reaction = ParticleTypes.SMOKE;
        }
        notes.save(guest);

        Compat.actionBar(player, message);
        level.sendParticles(reaction, guest.getX(), guest.getY() + guest.getBbHeight() * 0.8, guest.getZ(), 7,
                guest.getBbWidth() * 0.4, 0.25, guest.getBbWidth() * 0.4, 0.02);
        level.playSound(null, guest.blockPosition(), SoundEvents.FOX_EAT, SoundSource.NEUTRAL, 0.9F, 0.9F + guest.getRandom().nextFloat() * 0.2F);
        guest.heal(4.0F);
        RecipeJournalItem.record(player, guest.getName(), notes, Guests.knownClues(level, notes));

        // Holding the button should not go through a whole stack, or start eating the next one.
        Compat.startCooldown(player, dish, COOLDOWN_TICKS);
        if (!player.getAbilities().instabuild) {
            ItemStack remainder = Compat.remainder(dish);
            dish.shrink(1);
            Compat.give(player, remainder);
        }
    }
}
