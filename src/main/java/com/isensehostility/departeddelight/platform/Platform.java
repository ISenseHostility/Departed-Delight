package com.isensehostility.departeddelight.platform;

import java.nio.file.Path;

public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        //? if fabric {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        *///?} elif neoforge {
        return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        //?} else {
        /*return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
        *///?}
    }
}
