package com.isensehostility.departeddelight.entity;

import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.guest.Dishes;
import com.isensehostility.departeddelight.registry.ModEntities;
import com.isensehostility.departeddelight.registry.ModTags;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Times;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Turns up when the wrong food is served. It never attacks: it raids nearby containers for a snack
 * and leaves at dawn. Hand it a dish to calm it down, or defeat it to get the food back.
 */
public class HungrySpirit extends Vex {
    private static final int MAX_STOLEN = 4;
    private static final int SEARCH_RADIUS = 6;

    public HungrySpirit(EntityType<? extends Vex> type, Level level) {
        super(type, level);
    }

    /** Spawns a spirit above the table. */
    public static boolean summon(ServerLevel level, BlockPos table) {
        HungrySpirit spirit = new HungrySpirit(ModEntities.hungrySpirit(), level);
        Compat.moveTo(spirit, table.getX() + 0.5, table.getY() + 1.5, table.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F);
        spirit.setBoundOrigin(table);
        spirit.setPersistenceRequired();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, spirit.getX(), spirit.getY(), spirit.getZ(), 16, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, table, SoundEvents.VEX_CHARGE, SoundSource.HOSTILE, 1.0F, 0.7F);
        return level.addFreshEntity(spirit);
    }

    @Override
    protected void registerGoals() {
        // Deliberately none of the vex's own goals, which are all about attacking.
        goalSelector.addGoal(1, new StealFoodGoal(this));
        goalSelector.addGoal(2, new DriftGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount % 20 == 0 && level() instanceof ServerLevel level && Times.hasNights(level) && !Times.isNight(level)) {
            // Whatever it was still carrying has been eaten by now.
            vanish(level);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack dish = player.getItemInHand(hand);
        if (Dishes.typeOf(level(), dish) == null) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level && player instanceof ServerPlayer server) {
            ItemStack remainder = Compat.remainder(dish);
            if (!player.getAbilities().instabuild) {
                dish.shrink(1);
                Compat.give(player, remainder);
            }
            ItemStack stolen = getItemBySlot(EquipmentSlot.MAINHAND);
            if (!stolen.isEmpty()) {
                Compat.drop(this, stolen.copy());
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.6, getZ(), 6, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.8F, 1.5F);
            Compat.actionBar(player, Component.translatable("departeddelight.spirit.fed"));
            Compat.award(server, "no_hard_feelings");
            vanish(level);
        }
        return InteractionResult.SUCCESS;
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.4, getZ(), 12, 0.2, 0.3, 0.2, 0.02);
        discard();
    }

    //? if <26.1 {
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
    //?}

    /** It is a nuisance, not a danger, so it does not keep players from sleeping. */
    @Override
    public boolean isPreventingPlayerRest(/*? if >=1.21.2 {*//*ServerLevel level, *//*?}*/Player player) {
        return false;
    }

    private BlockPos home() {
        return getBoundOrigin() == null ? blockPosition() : getBoundOrigin();
    }

    private static class StealFoodGoal extends Goal {
        private final HungrySpirit spirit;
        private BlockPos target;
        private int nextSearch;

        StealFoodGoal(HungrySpirit spirit) {
            this.spirit = spirit;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!spirit.getMainHandItem().isEmpty() || spirit.tickCount < 40 || spirit.tickCount < nextSearch
                    || !ModConfig.get().spiritsStealFood || !(spirit.level() instanceof ServerLevel level) || !Compat.mobsMayGrief(level)) {
                return false;
            }
            nextSearch = spirit.tickCount + 40;
            target = Compat.nearest(spirit.home(), SEARCH_RADIUS, 3, pos -> isRaidable(level, pos));
            return target != null;
        }

        private static boolean isRaidable(ServerLevel level, BlockPos pos) {
            BlockEntity block = level.getBlockEntity(pos);
            return block instanceof Container container && !level.getBlockState(pos).is(ModTags.SPIRIT_PROOF)
                    && !Compat.isUnopenedLoot(block) && findFood(container) >= 0;
        }

        private static int findFood(Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (Compat.isFood(stack) && !stack.is(ModTags.NEVER_STOLEN)) {
                    return slot;
                }
            }
            return -1;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && spirit.getMainHandItem().isEmpty();
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public void tick() {
            Vec3 above = Vec3.atBottomCenterOf(target.above());
            if (spirit.distanceToSqr(above) > 1.5) {
                spirit.getMoveControl().setWantedPosition(above.x, above.y, above.z, 0.6);
                return;
            }
            if (spirit.level().getBlockEntity(target) instanceof Container container) {
                int slot = findFood(container);
                if (slot >= 0) {
                    ItemStack stolen = container.removeItem(slot, MAX_STOLEN);
                    container.setChanged();
                    spirit.setItemSlot(EquipmentSlot.MAINHAND, stolen);
                    spirit.setGuaranteedDrop(EquipmentSlot.MAINHAND);
                    spirit.playSound(SoundEvents.VEX_AMBIENT, 1.0F, 1.3F);
                }
            }
            target = null;
        }
    }

    /** Floats aimlessly around the table. */
    private static class DriftGoal extends Goal {
        private final HungrySpirit spirit;

        DriftGoal(HungrySpirit spirit) {
            this.spirit = spirit;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !spirit.getMoveControl().hasWanted() && spirit.getRandom().nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            RandomSource random = spirit.getRandom();
            BlockPos goal = spirit.home().offset(random.nextInt(11) - 5, random.nextInt(4), random.nextInt(11) - 5);
            if (spirit.level().isEmptyBlock(goal)) {
                spirit.getMoveControl().setWantedPosition(goal.getX() + 0.5, goal.getY() + 0.5, goal.getZ() + 0.5, 0.25);
            }
        }
    }
}
