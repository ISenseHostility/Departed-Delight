package com.isensehostility.departeddelight.guest;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;

/** Ghost villagers can make exactly one more trade. */
public final class LastTrade {
    private LastTrade() {
    }

    /** Puts every offer back in stock, at its normal price or half of it. */
    static void prepare(LivingEntity ghost) {
        if (ghost instanceof AbstractVillager villager) {
            for (MerchantOffer offer : villager.getOffers()) {
                offer.resetUses();
            }
            discount(villager);
        }
    }

    /** Also called whenever vanilla forgets all discounts, which it does when a trade screen opens or closes. */
    public static void discount(AbstractVillager ghost) {
        boolean halfPrice = Ghosts.isHonored(ghost);
        for (MerchantOffer offer : ghost.getOffers()) {
            offer.setSpecialPriceDiff(halfPrice ? -(offer.getBaseCostA().getCount() / 2) : 0);
        }
    }

    /** Closes the shop after the first trade. */
    public static void afterTrade(AbstractVillager ghost) {
        for (MerchantOffer offer : ghost.getOffers()) {
            offer.setToOutOfStock();
        }
        if (ghost.getTradingPlayer() != null) {
            // Cross out the other offers on the open screen as well.
            ghost.getTradingPlayer().sendMerchantOffers(ghost.getTradingPlayer().containerMenu.containerId, ghost.getOffers(), 1,
                    ghost.getVillagerXp(), false, false);
        }
    }
}
