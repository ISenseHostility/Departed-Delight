package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.ModConfig;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.util.Compat;
import com.isensehostility.departeddelight.util.Times;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Ghosts are ordinary creatures, restored from a keepsake and marked with a harmless attribute modifier.
 * Minecraft already saves modifiers and sends them to every client, so the mark needs no packets or
 * extra entity data, and ghosts of creatures from other mods keep their own model and behavior.
 */
public final class Ghosts {
    private static final Mark GHOST = new Mark("ghost");
    private static final Mark HONORED = new Mark("honored");
    private static final Mark STRENGTH = new Mark("honored_strength");

    private Ghosts() {
    }

    /** Works on both the server and the client. */
    public static boolean isGhost(LivingEntity entity) {
        return hasMark(entity, GHOST);
    }

    /** Whether the table was set with enough candles for this ghost. */
    public static boolean isHonored(LivingEntity entity) {
        return hasMark(entity, HONORED);
    }

    private static boolean hasMark(LivingEntity entity, Mark mark) {
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        return health != null && health.getModifier(mark.id) != null;
    }

    /** Raises an attribute by a share of its base value. A share of zero only leaves the mark. */
    private static void boost(AttributeInstance attribute, Mark mark, double share) {
        if (attribute != null) {
            attribute.removeModifier(mark.id);
            attribute.addPermanentModifier(mark.modifier(share));
        }
    }

    /**
     * Brings a guest back for a visit.
     *
     * @param gift    whether the guest will help, or only stay for a short while
     * @param honored whether enough candles were lit
     * @return the ghost, or null if the creature no longer exists, for example because its mod was removed
     */
    public static LivingEntity summon(ServerLevel level, BlockPos table, Keepsake keepsake, boolean gift, boolean honored) {
        Entity entity = Compat.load(keepsake.entity(), level);
        if (!(entity instanceof LivingEntity ghost)) {
            return null;
        }
        BlockPos spot = findSpot(level, table, ghost);
        Compat.moveTo(ghost, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F);
        boost(ghost.getAttribute(Attributes.MAX_HEALTH), GHOST, 0.0);
        if (honored) {
            boost(ghost.getAttribute(Attributes.MAX_HEALTH), HONORED, 0.0);
        }
        ghost.setHealth(ghost.getMaxHealth());
        Compat.makeInvulnerable(ghost);
        if (ghost instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        if (ghost instanceof TamableAnimal pet) {
            pet.setOrderedToSit(false);
            pet.setInSittingPose(false);
        }
        if (ghost instanceof DepartedPlayer) {
            ghost.setCustomName(keepsake.name());
        }

        Gift kind = ghost instanceof DepartedPlayer ? Gift.EXPERIENCE : Gift.of(ghost);
        GuestNotes notes = GuestNotes.of(ghost);
        notes.put(GuestNotes.TABLE, table.asLong());
        if (gift) {
            notes.put(GuestNotes.GIFT, kind.name());
        }
        // Stored with the ghost, so that it also leaves on time if it was unloaded at dawn or the sun never rises.
        long night = Times.ticksUntilDawn(level);
        notes.put(GuestNotes.LEAVES_AT, level.getGameTime() + (gift ? night : Math.min(night, ModConfig.get().shortVisitSeconds * 20L)));
        notes.save(ghost);
        if (gift) {
            prepare(level, ghost, kind, honored, keepsake);
        }

        level.addFreshEntity(ghost);
        puff(level, ghost, 24);
        level.playSound(null, ghost.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 0.7F);
        return ghost;
    }

    private static BlockPos findSpot(ServerLevel level, BlockPos table, LivingEntity ghost) {
        for (int distance = 1; distance <= 3; distance++) {
            for (BlockPos pos : BlockPos.randomInCube(level.getRandom(), 24, table, distance)) {
                Compat.moveTo(ghost, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F);
                if (!pos.equals(table) && level.noCollision(ghost)
                        && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                    return pos.immutable();
                }
            }
        }
        return table.above();
    }

    /** Gifts that are handed over once, when the guest arrives. */
    private static void prepare(ServerLevel level, LivingEntity ghost, Gift gift, boolean honored, Keepsake keepsake) {
        switch (gift) {
            case GUARD -> {
                if (honored) {
                    boost(ghost.getAttribute(Attributes.ATTACK_DAMAGE), STRENGTH, 1.0);
                }
            }
            case WARD -> {
                if (honored) {
                    for (ItemStack find : Compat.rollGift(level, ghost, "gameplay/cat_find")) {
                        Compat.drop(ghost, find);
                    }
                }
            }
            case MOUNT -> {
                if (ghost instanceof AbstractHorse horse) {
                    saddle(horse);
                }
                if (honored) {
                    boost(ghost.getAttribute(Attributes.MOVEMENT_SPEED), STRENGTH, 0.35);
                }
            }
            case TRADE, FARM -> LastTrade.prepare(ghost);
            case EXPERIENCE -> {
                double share = honored ? ModConfig.get().experienceReturnedHonored : ModConfig.get().experienceReturned;
                int points = (int) Math.round(keepsake.lostExperience() * share);
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(java.util.UUID.fromString(keepsake.notes().get(GuestNotes.GUEST)));
                if (owner != null && owner.level() == level && owner.distanceToSqr(ghost) < 64 * 64) {
                    owner.giveExperiencePoints(points);
                    level.playSound(null, owner.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 0.8F);
                } else {
                    ExperienceOrb.award(level, ghost.position(), points);
                }
            }
            default -> {
            }
        }
    }

    private static void saddle(AbstractHorse horse) {
        //? if >=1.21.5 {
        /*horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        *///?} elif >=1.21 {
        if (horse.isSaddleable()) {
            horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        }
        //?} else {
        /*if (horse.isSaddleable()) {
            horse.equipSaddle(null);
        }
        *///?}
    }

    /** Called about once per second for every ghost on the server. */
    public static void tick(ServerLevel level, LivingEntity ghost) {
        GuestNotes notes = GuestNotes.of(ghost);
        if (level.getGameTime() >= notes.number(GuestNotes.LEAVES_AT) || !Times.isNight(level)) {
            sayGoodbye(level, ghost);
            return;
        }
        puff(level, ghost, 2);
        BlockPos table = notes.has(GuestNotes.TABLE) ? BlockPos.of(notes.number(GuestNotes.TABLE)) : ghost.blockPosition();
        if (notes.has(GuestNotes.GIFT)) {
            Chores.work(level, ghost, Gift.byName(notes.get(GuestNotes.GIFT)), table, isHonored(ghost));
        } else {
            Chores.strollNear(ghost, table);
        }
    }

    public static void sayGoodbye(ServerLevel level, LivingEntity ghost) {
        ghost.ejectPassengers();
        puff(level, ghost, 30);
        level.playSound(null, ghost.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 0.5F);
        for (Player player : level.players()) {
            if (player.distanceToSqr(ghost) < 32 * 32) {
                Compat.actionBar(player, Component.translatable("departeddelight.visit.goodbye", ghost.getName()));
            }
        }
        ghost.discard();
    }

    /**
     * What happens when a player interacts with a ghost.
     *
     * @return true if the ghost handled it, false to let Minecraft continue, for example to open the trade screen
     */
    public static boolean interact(Player player, LivingEntity ghost) {
        Gift gift = Gift.of(ghost);
        // Clients do not know the notes, so they only predict and the server decides.
        boolean helps = player.level().isClientSide() || GuestNotes.of(ghost).has(GuestNotes.GIFT);
        if (helps && (gift == Gift.TRADE || gift == Gift.FARM)) {
            return false;
        }
        if (player instanceof ServerPlayer server && server.level() instanceof ServerLevel level) {
            if (helps && gift == Gift.MOUNT && !server.isSecondaryUseActive() && !ghost.isVehicle()) {
                server.startRiding(ghost);
            } else {
                puff(level, ghost, 6);
                Compat.actionBar(server, Component.translatable("departeddelight.visit.touch", ghost.getName()));
            }
        }
        return true;
    }

    static void puff(ServerLevel level, Entity ghost, int count) {
        level.sendParticles(ParticleTypes.SOUL, ghost.getX(), ghost.getY() + ghost.getBbHeight() * 0.5, ghost.getZ(), count,
                ghost.getBbWidth() * 0.5, ghost.getBbHeight() * 0.4, ghost.getBbWidth() * 0.5, 0.01);
    }

    /** Whether a visiting ghost keeps this creeper from exploding. */
    public static boolean calms(ServerLevel level, LivingEntity creeper) {
        return Chores.isWarded(level, creeper);
    }

    /** All ghosts currently visiting near a position. */
    public static List<LivingEntity> near(ServerLevel level, BlockPos pos, double distance) {
        return level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(distance), Ghosts::isGhost);
    }

    /** An attribute modifier id. These were UUIDs before Minecraft 1.21. */
    private static final class Mark {
        //? if >=1.21 {
        private final net.minecraft.resources.ResourceLocation id;

        private Mark(String name) {
            this.id = DepartedDelight.id(name);
        }

        private AttributeModifier modifier(double share) {
            return new AttributeModifier(id, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        //?} else {
        /*private final java.util.UUID id;

        private Mark(String name) {
            this.id = java.util.UUID.nameUUIDFromBytes(DepartedDelight.id(name).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        private AttributeModifier modifier(double share) {
            return new AttributeModifier(id, "Departed Delight", share, AttributeModifier.Operation.MULTIPLY_BASE);
        }
        *///?}
    }
}
