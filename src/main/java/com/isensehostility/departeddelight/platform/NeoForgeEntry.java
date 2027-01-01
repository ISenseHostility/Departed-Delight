package com.isensehostility.departeddelight.platform;

//? if neoforge {
import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.client.ClientSetup;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.registry.ModEntities;
import com.isensehostility.departeddelight.registry.ModRegistry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(DepartedDelight.MOD_ID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus bus, Dist side) {
        DepartedDelight.init();
        bus.addListener(NeoForgeEntry::register);
        bus.addListener(NeoForgeEntry::addAttributes);
        if (side.isClient()) {
            bus.addListener(ClientSetup::registerRenderers);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(RegisterEvent event) {
        ModRegistry.create(event.getRegistryKey(), (id, value) -> event.register((ResourceKey) event.getRegistryKey(), id, () -> value));
    }

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.hungrySpirit(), HungrySpirit.createAttributes().build());
        event.put(ModEntities.departedPlayer(), DepartedPlayer.createAttributes().build());
    }
}
//?}
