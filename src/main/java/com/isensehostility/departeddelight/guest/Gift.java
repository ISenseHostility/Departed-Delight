package com.isensehostility.departeddelight.guest;

import com.isensehostility.departeddelight.registry.ModTags;
import com.isensehostility.departeddelight.util.Compat;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

/** How a ghost says thank you for its favorite dish. */
public enum Gift {
    /** Fights monsters near the table. */
    GUARD("guards"),
    /** Keeps creepers and phantoms away. */
    WARD("wards"),
    /** Can be ridden until dawn. */
    MOUNT("mounts"),
    /** Harvests and replants crops. */
    FARM("villagers"),
    /** Offers one last trade. */
    TRADE("villagers"),
    /** Keeps you company and lifts your spirits. */
    COMPANY("companions"),
    /** Returns experience lost in death. */
    EXPERIENCE("villagers");

    private final String favorites;

    Gift(String favorites) {
        this.favorites = favorites;
    }

    /** The item tag path listing what this kind of guest prefers. */
    public String favoritesTag() {
        return "favorites/" + favorites;
    }

    public Component description() {
        return Component.translatable("departeddelight.gift." + name().toLowerCase(java.util.Locale.ROOT));
    }

    public static Gift byName(String name) {
        for (Gift gift : values()) {
            if (gift.name().equals(name)) {
                return gift;
            }
        }
        return COMPANY;
    }

    public static Gift of(LivingEntity guest) {
        if (guest instanceof Villager villager) {
            return isFarmer(villager) ? FARM : TRADE;
        }
        if (Compat.is(guest, ModTags.GUARDS)) {
            return GUARD;
        }
        if (Compat.is(guest, ModTags.WARDS)) {
            return WARD;
        }
        return Compat.is(guest, ModTags.MOUNTS) ? MOUNT : COMPANY;
    }

    private static boolean isFarmer(Villager villager) {
        //? if >=1.21.5 {
        /*return villager.getVillagerData().profession().is(VillagerProfession.FARMER);
        *///?} else {
        return villager.getVillagerData().getProfession() == VillagerProfession.FARMER;
        //?}
    }
}
