package com.isensehostility.departeddelight;

import com.isensehostility.departeddelight.platform.Platform;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DepartedDelight {
    public static final String MOD_ID = "departeddelight";
    public static final Logger LOGGER = LoggerFactory.getLogger("Departed Delight");

    private DepartedDelight() {
    }

    /** Called once by every loader entry point, before registration. */
    public static void init() {
        ModConfig.load(Platform.configDir());
    }

    public static ResourceLocation id(String path) {
        return id(MOD_ID, path);
    }

    public static ResourceLocation id(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }
}
