package com.isensehostility.departeddelight.platform;

//? if fabric {
/*import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.registry.ModEntities;
import com.isensehostility.departeddelight.registry.ModRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        DepartedDelight.init();
        ModRegistry.ORDER.forEach(FabricEntry::register);
        FabricDefaultAttributeRegistry.register(ModEntities.hungrySpirit(), HungrySpirit.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.departedPlayer(), DepartedPlayer.createAttributes());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(ResourceKey<? extends Registry<?>> key) {
        Registry registry = (Registry) BuiltInRegistries.REGISTRY.getOptional(key.location()).orElseThrow();
        ModRegistry.create(key, (id, value) -> Registry.register(registry, id, value));
    }
}
*///?}
