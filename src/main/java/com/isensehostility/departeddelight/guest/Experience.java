package com.isensehostility.departeddelight.guest;

import net.minecraft.world.entity.player.Player;

/** Vanilla's experience curve, used to work out what a death really cost. */
final class Experience {
    private Experience() {
    }

    /** All points the player has, minus the few that vanilla drops as orbs. */
    static int lostOnDeath(Player player) {
        int level = player.experienceLevel;
        int total = pointsForLevel(level) + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
        return Math.max(0, total - Math.min(level * 7, 100));
    }

    private static int pointsForLevel(int level) {
        // Cap the level so that commands like "/xp set 1000000 levels" cannot overflow.
        double l = Math.min(level, 20000);
        double points;
        if (l <= 16) {
            points = l * l + 6 * l;
        } else if (l <= 31) {
            points = 2.5 * l * l - 40.5 * l + 360;
        } else {
            points = 4.5 * l * l - 162.5 * l + 2220;
        }
        return (int) points;
    }
}
