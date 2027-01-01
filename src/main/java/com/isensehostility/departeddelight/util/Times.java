package com.isensehostility.departeddelight.util;

import net.minecraft.world.level.Level;

/** Night, dawn and moon phase, independent of how each Minecraft version stores the time. */
public final class Times {
    private static final int DAY_LENGTH = 24000;
    private static final int NIGHTFALL = 12600;
    private static final int DAWN = 23400;

    private Times() {
    }

    private static long dayTime(Level level) {
        //? if >=26.1 {
        /*return level.getOverworldClockTime();
        *///?} else {
        return level.getDayTime();
        //?}
    }

    /** Whether this dimension has nights at all. */
    public static boolean hasNights(Level level) {
        return !level.dimensionType().hasFixedTime();
    }

    public static boolean isNight(Level level) {
        long time = Math.floorMod(dayTime(level), (long) DAY_LENGTH);
        return hasNights(level) && time >= NIGHTFALL && time < DAWN;
    }

    /** How long this night still lasts. 0 by day. */
    public static long ticksUntilDawn(Level level) {
        return isNight(level) ? DAWN - Math.floorMod(dayTime(level), (long) DAY_LENGTH) : 0;
    }

    public static boolean isFullMoon(Level level) {
        return Math.floorMod(today(level), 8L) == 0;
    }

    /** The number of the current day. A night belongs to the day it started on. */
    public static long today(Level level) {
        return Math.floorDiv(dayTime(level), (long) DAY_LENGTH);
    }
}
