package com.isensehostility.departeddelight.platform;

//? if forge {
/*import com.isensehostility.departeddelight.DepartedDelight;
import com.isensehostility.departeddelight.client.ClientSetup;
import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.registry.ModEntities;
import com.isensehostility.departeddelight.registry.ModRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(DepartedDelight.MOD_ID)
public final class ForgeEntry {
    public ForgeEntry() {
        DepartedDelight.init();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(ForgeEntry::register);
        bus.addListener(ForgeEntry::addAttributes);
        if (FMLEnvironment.dist.isClient()) {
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
*///?}
