package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/** What ghosts do all night, one step per second. */
final class Chores {
    /** How far guests may wander from their table, in blocks. */
    private static final double HOME_RADIUS = 9.0;

    private Chores() {
    }

    static void work(ServerLevel level, LivingEntity ghost, Gift gift, BlockPos table, boolean honored) {
        switch (gift) {
            case GUARD -> {
                guard(level, ghost, table);
                stayNear(ghost, table);
            }
            case WARD -> {
                ward(level, ghost);
                stayNear(ghost, table);
            }
            case FARM -> farm(level, ghost, table, honored);
            case TRADE, EXPERIENCE -> strollNear(ghost, table);
            case COMPANY -> {
                keepCompany(level, ghost, honored);
                stayNear(ghost, table);
            }
            case MOUNT -> {
            }
        }
    }

    private static void guard(ServerLevel level, LivingEntity ghost, BlockPos table) {
        if (!(ghost instanceof Mob guard) || guard.getTarget() != null && guard.getTarget().isAlive()) {
            return;
        }
        // Protect the owner if they are around, and the table if they are not.
        LivingEntity owner = ownerNear(ghost, table);
        int radius = ModConfig.get().guardRadius;
        AABB area = owner != null ? owner.getBoundingBox().inflate(radius) : new AABB(table).inflate(radius);
        level.getEntitiesOfClass(Mob.class, area, mob -> isThreat(mob) && guard.getSensing().hasLineOfSight(mob))
                .stream().min(Comparator.comparingDouble(guard::distanceToSqr)).ifPresent(guard::setTarget);
    }

    /** Leaves alone what explodes, what only fights back, and what somebody cares about. */
    private static boolean isThreat(Mob mob) {
        return mob instanceof Enemy && mob.isAlive() && !mob.isInvulnerable() && !(mob instanceof Creeper) && !(mob instanceof NeutralMob)
                && !mob.hasCustomName() && !(mob instanceof ZombieVillager villager && villager.isConverting());
    }

    /** The owner of a pet, if they are close enough to the table to be followed. */
    private static LivingEntity ownerNear(LivingEntity ghost, BlockPos table) {
        LivingEntity owner = ghost instanceof TamableAnimal pet ? pet.getOwner() : null;
        double radius = ModConfig.get().guardRadius * 2.0;
        return owner != null && owner.level() == ghost.level() && owner.distanceToSqr(Vec3.atCenterOf(table)) < radius * radius ? owner : null;
    }

    private static void stayNear(LivingEntity ghost, BlockPos table) {
        if (ownerNear(ghost, table) == null && !(ghost instanceof Mob mob && mob.getTarget() != null)) {
            strollNear(ghost, table);
        }
    }

    /** Whether a ghost that keeps creepers away is visiting nearby. */
    static boolean isWarded(ServerLevel level, LivingEntity monster) {
        for (LivingEntity ghost : Ghosts.near(level, monster.blockPosition(), ModConfig.get().guardRadius)) {
            if (Gift.WARD.name().equals(GuestNotes.of(ghost).get(GuestNotes.GIFT))) {
                return true;
            }
        }
        return false;
    }

    private static void ward(ServerLevel level, LivingEntity ghost) {
        AABB area = ghost.getBoundingBox().inflate(ModConfig.get().guardRadius);
        for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, area)) {
            creeper.setTarget(null);
            creeper.setSwellDir(-1);
            Vec3 away = LandRandomPos.getPosAway(creeper, 16, 7, ghost.position());
            if (away != null) {
                creeper.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
            }
        }
        for (Phantom phantom : level.getEntitiesOfClass(Phantom.class, area.inflate(0, 24, 0))) {
            phantom.setTarget(null);
        }
    }

    private static void keepCompany(ServerLevel level, LivingEntity ghost, boolean honored) {
        for (Player player : level.getEntitiesOfClass(Player.class, ghost.getBoundingBox().inflate(16))) {
            Compat.keepEffect(player, "minecraft:regeneration", 10);
            if (honored) {
                Compat.keepEffect(player, "minecraft:luck", 15);
            }
        }
    }

    private static void farm(ServerLevel level, LivingEntity ghost, BlockPos table, boolean honored) {
        if (!Compat.mobsMayGrief(level)) {
            strollNear(ghost, table);
            return;
        }
        int radius = ModConfig.get().farmRadius;
        BlockPos ripe = null;
        BlockPos growing = null;
        int seen = 0;
        for (BlockPos pos : BlockPos.betweenClosed(table.offset(-radius, -2, -radius), table.offset(radius, 2, radius))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop)) {
                continue;
            }
            if (!crop.isMaxAge(state)) {
                // Pick one growing crop at random.
                if (level.getRandom().nextInt(++seen) == 0) {
                    growing = pos.immutable();
                }
            } else if (ripe == null || ghost.distanceToSqr(Vec3.atCenterOf(pos)) < ghost.distanceToSqr(Vec3.atCenterOf(ripe))) {
                ripe = pos.immutable();
            }
        }
        if (honored && growing != null && level.getRandom().nextInt(3) == 0) {
            grow(level, growing);
        }
        if (ripe == null) {
            strollNear(ghost, table);
        } else if (ghost.distanceToSqr(Vec3.atCenterOf(ripe)) < 6.5) {
            harvest(level, ripe);
        } else if (ghost instanceof Mob mob) {
            Path path = mob.getNavigation().createPath(ripe, 1);
            if (path != null && path.canReach()) {
                mob.getNavigation().moveTo(path, 0.6);
            } else {
                // Ghosts do not mind fences.
                Ghosts.puff(level, ghost, 8);
                Compat.moveTo(ghost, ripe.getX() + 0.5, ripe.getY(), ripe.getZ() + 0.5, ghost.getYRot());
            }
        }
    }

    private static void harvest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        Item seed = state.getBlock().asItem();
        boolean replanted = false;
        for (ItemStack drop : Compat.drops(level, pos, state)) {
            if (!replanted && drop.is(seed)) {
                drop.shrink(1);
                replanted = true;
            }
            Compat.popResource(level, pos, drop);
        }
        level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    private static void grow(ServerLevel level, BlockPos pos) {
        if (Compat.grow(level, pos, level.getBlockState(pos))) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
        }
    }

    /** Small walks around the table. A guest that strayed is called back, even if it was on its way elsewhere. */
    static void strollNear(LivingEntity ghost, BlockPos table) {
        if (!(ghost instanceof PathfinderMob mob)) {
            return;
        }
        Vec3 goal = null;
        if (mob.distanceToSqr(Vec3.atCenterOf(table)) > HOME_RADIUS * HOME_RADIUS) {
            goal = Vec3.atBottomCenterOf(table);
        } else if (mob.getNavigation().isDone() && mob.getRandom().nextInt(6) == 0) {
            goal = LandRandomPos.getPos(mob, 5, 3);
        }
        if (goal != null) {
            mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 0.5);
        }
    }
}
