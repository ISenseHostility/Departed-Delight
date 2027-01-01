package com.isensehostility.departeddelight.table;

import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.guest.Dishes;
import com.isensehostility.departeddelight.guest.Ghosts;
import com.isensehostility.departeddelight.guest.Gift;
import com.isensehostility.departeddelight.guest.GuestNotes;
import com.isensehostility.departeddelight.guest.Guests;
import com.isensehostility.departeddelight.guest.Keepsake;
import com.isensehostility.departeddelight.item.RecipeJournalItem;
import com.isensehostility.departeddelight.registry.ModBlocks;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Times;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
//? if >=1.21
import net.minecraft.core.HolderLookup;

/** Holds the place setting, waits for night, and decides who comes to dinner. */
public class MemorialTableBlockEntity extends BlockEntity {
    private static final int ARRIVAL_TICKS = 60;
    private static final int FULL_HOUSE = 3;

    private ItemStack keepsake = ItemStack.EMPTY;
    private ItemStack dish = ItemStack.EMPTY;
    /** Counts down while the guest is on the way. Not saved: after a restart the table simply starts over. */
    private int arrival;
    /** Whether this visit was called by a feast instead of a dish on the table. */
    private boolean feast;

    public MemorialTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MEMORIAL_TABLE_ENTITY, pos, state);
    }

    public ItemStack keepsake() {
        return keepsake;
    }

    public ItemStack dish() {
        return dish;
    }

    // --- Setting the table ------------------------------------------------

    boolean interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            return hand == InteractionHand.MAIN_HAND && clear(player);
        }
        boolean isKeepsake = Keepsake.read(held) != null;
        if (isKeepsake ? !keepsake.isEmpty() : !dish.isEmpty() || !isServable(held)) {
            return false;
        }
        if (!level.isClientSide()) {
            ItemStack placed = held.copy();
            placed.setCount(1);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (isKeepsake) {
                keepsake = placed;
            } else {
                dish = placed;
            }
            arrival = 0;
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
            changed();
            explain(player);
        }
        return true;
    }

    private boolean isServable(ItemStack stack) {
        return Compat.isFood(stack) || Dishes.typeOf(level, stack) != null;
    }

    /** Takes the dish back first, then the keepsake. */
    private boolean clear(Player player) {
        if (dish.isEmpty() && keepsake.isEmpty()) {
            return false;
        }
        if (!level.isClientSide()) {
            ItemStack taken;
            if (!dish.isEmpty()) {
                taken = dish;
                dish = ItemStack.EMPTY;
            } else {
                taken = keepsake;
                keepsake = ItemStack.EMPTY;
            }
            arrival = 0;
            Compat.give(player, taken);
            changed();
        }
        return true;
    }

    /** Tells the player what the table is still waiting for. */
    private void explain(Player player) {
        Keepsake memory = Keepsake.read(keepsake);
        Component message;
        if (memory == null) {
            message = Component.translatable("departeddelight.table.needs_keepsake");
        } else if (!Times.hasNights(level)) {
            message = Component.translatable("departeddelight.table.no_nights");
        } else if (memory.nightsToRest(level) > 0) {
            message = Component.translatable("departeddelight.table.resting", memory.name(), memory.nightsToRest(level));
        } else if (dish.isEmpty()) {
            message = Component.translatable("departeddelight.table.needs_dish", memory.name());
        } else if (!Times.isNight(level)) {
            message = Component.translatable("departeddelight.table.wait_for_night", memory.name());
        } else {
            message = Component.translatable("departeddelight.table.on_the_way", memory.name());
        }
        Compat.actionBar(player, message);
    }

    // --- Waiting for the guest --------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, MemorialTableBlockEntity table) {
        if (level instanceof ServerLevel server) {
            table.tick(server);
        }
    }

    private void tick(ServerLevel level) {
        if (arrival > 0) {
            if (arrival % 5 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1,
                        worldPosition.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0.01);
            }
            if (--arrival == 0) {
                serve(level);
            }
            return;
        }
        if (level.getGameTime() % 20 != 0 || keepsake.isEmpty() || !Times.isNight(level)) {
            return;
        }
        Keepsake memory = Keepsake.read(keepsake);
        if (memory == null || memory.nightsToRest(level) > 0) {
            return;
        }
        feast = dish.isEmpty();
        if (!feast || ModConfig.get().feastNight && Times.isFullMoon(level) && Feasts.anyLeft(level, worldPosition)) {
            arrival = ARRIVAL_TICKS;
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
    }

    private void serve(ServerLevel level) {
        Keepsake memory = Keepsake.read(keepsake);
        // Somebody else may have finished the feast while this guest was on the way.
        if (memory == null || feast && !Feasts.takeServing(level, worldPosition)) {
            return;
        }
        GuestNotes notes = memory.notes();
        ItemStack served = dish;
        if (!feast) {
            ItemStack remainder = Compat.remainder(served);
            dish = ItemStack.EMPTY;
            Compat.popResource(level, worldPosition.above(), remainder);
        }
        level.playSound(null, worldPosition, SoundEvents.FOX_EAT, SoundSource.BLOCKS, 1.0F, 0.7F);

        if (feast || Compat.id(served.getItem()).equals(notes.get(GuestNotes.FAVORITE))) {
            welcome(level, memory, notes);
        } else if (Dishes.typeOf(level, served) == notes.foodType()) {
            shortVisit(level, memory, notes);
        } else {
            disappoint(level, memory);
        }
        changed();
    }

    private void welcome(ServerLevel level, Keepsake memory, GuestNotes notes) {
        boolean honored = Feasts.litCandles(level, worldPosition) >= ModConfig.get().candlesForHonor;
        LivingEntity ghost = Ghosts.summon(level, worldPosition, memory, true, honored);
        if (ghost == null) {
            tell(level, Component.translatable("departeddelight.visit.lost", memory.name()));
            memory.rest(level, 1);
            return;
        }
        if (!feast) {
            notes.put(GuestNotes.TYPE_KNOWN, true).put(GuestNotes.FAVORITE_KNOWN, true);
            memory.saveNotes(notes);
        }
        memory.rest(level, ModConfig.get().restNights);
        Gift gift = memory.isPlayer() ? Gift.EXPERIENCE : Gift.of(ghost);
        tell(level, Component.translatable(honored ? "departeddelight.visit.honored" : "departeddelight.visit.welcome",
                memory.name(), gift.description()));
        boolean fullHouse = feast && Ghosts.near(level, worldPosition, 16).size() >= FULL_HOUSE;
        for (ServerPlayer player : nearbyPlayers(level)) {
            Compat.award(player, "dinner_for_one_more");
            if (fullHouse) {
                Compat.award(player, "full_house");
            }
        }
        if (memory.isPlayer()) {
            // Lost experience can only be returned once.
            keepsake = ItemStack.EMPTY;
        }
    }

    private void shortVisit(ServerLevel level, Keepsake memory, GuestNotes notes) {
        LivingEntity ghost = Ghosts.summon(level, worldPosition, memory, false, false);
        if (ghost != null) {
            tell(level, Guests.revealClue(level, notes, memory.name()));
            memory.saveNotes(notes);
            for (ServerPlayer player : nearbyPlayers(level)) {
                RecipeJournalItem.record(player, memory.name(), notes, Guests.knownClues(level, notes));
            }
        }
        memory.rest(level, 1);
    }

    private void disappoint(ServerLevel level, Keepsake memory) {
        memory.rest(level, 1);
        if (ModConfig.get().hungrySpirits && HungrySpirit.summon(level, worldPosition)) {
            tell(level, Component.translatable("departeddelight.visit.hungry_spirit", memory.name()));
        } else {
            tell(level, Component.translatable("departeddelight.visit.nobody", memory.name()));
        }
    }

    private void tell(ServerLevel level, Component message) {
        for (ServerPlayer player : nearbyPlayers(level)) {
            Compat.actionBar(player, message);
        }
    }

    private java.util.List<ServerPlayer> nearbyPlayers(ServerLevel level) {
        return level.getPlayers(player -> player.distanceToSqr(Vec3.atCenterOf(worldPosition)) < 32 * 32);
    }

    // --- Saving and syncing -----------------------------------------------

    void dropContents() {
        if (level != null) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), keepsake);
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), dish);
            keepsake = ItemStack.EMPTY;
            dish = ItemStack.EMPTY;
        }
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    //? if >=1.21.6 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropContents();
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        output.store("Keepsake", ItemStack.OPTIONAL_CODEC, keepsake);
        output.store("Dish", ItemStack.OPTIONAL_CODEC, dish);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        keepsake = input.read("Keepsake", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        dish = input.read("Dish", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }
    *///?} elif >=1.21 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Keepsake", keepsake.saveOptional(registries));
        tag.put("Dish", dish.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        keepsake = ItemStack.parseOptional(registries, tag.getCompound("Keepsake"));
        dish = ItemStack.parseOptional(registries, tag.getCompound("Dish"));
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Keepsake", keepsake.save(new CompoundTag()));
        tag.put("Dish", dish.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        keepsake = ItemStack.of(tag.getCompound("Keepsake"));
        dish = ItemStack.of(tag.getCompound("Dish"));
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?} elif >=1.21 {
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    //?} else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    *///?}
}
