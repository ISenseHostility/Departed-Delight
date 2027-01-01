package com.isensehostility.departeddelight.registry;

import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Created on first use, because the spawn egg needs its entity before entities are registered. */
public final class ModEntities {
    private static EntityType<HungrySpirit> hungrySpirit;
    private static EntityType<DepartedPlayer> departedPlayer;

    private ModEntities() {
    }

    public static EntityType<HungrySpirit> hungrySpirit() {
        if (hungrySpirit == null) {
            hungrySpirit = build("hungry_spirit", EntityType.Builder.<HungrySpirit>of(HungrySpirit::new, MobCategory.MONSTER)
                    .fireImmune().sized(0.4F, 0.8F).clientTrackingRange(8));
        }
        return hungrySpirit;
    }

    public static EntityType<DepartedPlayer> departedPlayer() {
        if (departedPlayer == null) {
            departedPlayer = build("departed_player", EntityType.Builder.<DepartedPlayer>of(DepartedPlayer::new, MobCategory.MISC)
                    .fireImmune().sized(0.6F, 1.8F).clientTrackingRange(10));
        }
        return departedPlayer;
    }

    private static <T extends Entity> EntityType<T> build(String name, EntityType.Builder<T> builder) {
        //? if >=1.21.2 {
        /*return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, DepartedDelight.id(name)));
        *///?} elif fabric && >=1.21 {
        /*// Skips a data fixer lookup that modded entities never pass. Crashes before Minecraft 1.21.
        return builder.build(null);
        *///?} else {
        return builder.build(DepartedDelight.id(name).toString());
        //?}
    }
}
