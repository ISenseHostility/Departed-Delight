package com.isensehostility.departeddelight.client;

import com.isensehostility.departeddelight.DepartedDelight;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
//? if <26.4
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repaints creature textures in the soft, see-through teal of a ghost, keeping their light and dark areas.
 * Each texture is repainted once, the first time a ghost needs it, so creatures from other mods
 * and resource packs work without shipping any extra files.
 */
public final class GhostTextures {
    /** From the darkest to the brightest pixel. */
    private static final int[] PALETTE = {0x10324A, 0x175A6C, 0x2B8F98, 0x57C6C3, 0x9CEBDC, 0xDCFFF0};
    /** How much of the original color shines through. */
    private static final float ORIGINAL = 0.14F;
    private static final float ALPHA = 0.72F;
    /** Downloaded skins may still be on their way to the graphics card when they are first used. */
    private static final long SKIN_DELAY = 1000;

    private static final Map<ResourceLocation, Optional<ResourceLocation>> REPAINTED = new HashMap<>();
    private static final Map<ResourceLocation, Long> FIRST_SEEN = new HashMap<>();
    private static List<PackResources> packs = List.of();

    private GhostTextures() {
    }

    /** The ghostly version of a texture, or null if it is not ready or cannot be read. */
    public static ResourceLocation get(ResourceLocation original) {
        // Resource packs may have changed the original.
        List<PackResources> current = Minecraft.getInstance().getResourceManager().listPacks().toList();
        if (!current.equals(packs)) {
            REPAINTED.values().forEach(texture -> texture.ifPresent(GhostTextures::release));
            REPAINTED.clear();
            FIRST_SEEN.clear();
            packs = current;
        }
        Optional<ResourceLocation> known = REPAINTED.get(original);
        if (known == null) {
            known = create(original);
            if (known == null) {
                return null;
            }
            REPAINTED.put(original, known);
        }
        return known.orElse(null);
    }

    /** Returns null to try again later. */
    private static Optional<ResourceLocation> create(ResourceLocation original) {
        try {
            NativeImage image;
            var file = Minecraft.getInstance().getResourceManager().getResource(original);
            if (file.isPresent()) {
                try (InputStream stream = file.get().open()) {
                    image = NativeImage.read(stream);
                }
            } else if (System.currentTimeMillis() - FIRST_SEEN.computeIfAbsent(original, id -> System.currentTimeMillis()) < SKIN_DELAY) {
                return null;
            } else {
                image = copyOfLoaded(original);
            }
            if (image == null) {
                return Optional.empty();
            }
            repaint(image);
            ResourceLocation id = DepartedDelight.id("ghost/" + original.getNamespace() + "/" + original.getPath());
            register(id, image);
            return Optional.of(id);
        } catch (IOException | RuntimeException e) {
            DepartedDelight.LOGGER.warn("Could not repaint {} for a ghost", original, e);
            return Optional.empty();
        }
    }

    private static void repaint(NativeImage image) {
        int[] histogram = new int[256];
        int pixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int color = pixel(image, x, y);
                if (color >>> 24 > 25) {
                    histogram[brightness(color)]++;
                    pixels++;
                }
            }
        }
        int darkest = percentile(histogram, pixels * 0.02F);
        int brightest = Math.max(darkest + 1, percentile(histogram, pixels * 0.98F));
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int color = pixel(image, x, y);
                if (color >>> 24 == 0) {
                    continue;
                }
                float plain = brightness(color) / 255.0F;
                float stretched = clamp((brightness(color) - darkest) / (float) (brightest - darkest));
                // Dark creatures get lifted, so that a ghost always glows, but a black cat stays darker than a white wolf.
                int ghost = mix(palette(0.2F + 0.77F * (0.4F * plain + 0.6F * stretched)), color, ORIGINAL);
                setPixel(image, x, y, Math.round((color >>> 24) * ALPHA) << 24 | ghost);
            }
        }
    }

    private static int percentile(int[] histogram, float rank) {
        int seen = 0;
        for (int value = 0; value < histogram.length; value++) {
            seen += histogram[value];
            if (seen > rank) {
                return value;
            }
        }
        return histogram.length - 1;
    }

    private static int brightness(int color) {
        return ((color >> 16 & 255) * 77 + (color >> 8 & 255) * 150 + (color & 255) * 29) >> 8;
    }

    private static int palette(float position) {
        float scaled = clamp(position) * (PALETTE.length - 1);
        int index = Math.min((int) scaled, PALETTE.length - 2);
        return mix(PALETTE[index], PALETTE[index + 1], scaled - index);
    }

    private static int mix(int from, int to, float share) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255;
            int b = to >> shift & 255;
            mixed |= Math.round(a + (b - a) * share) << shift;
        }
        return mixed;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    // --- Graphics, which changed a lot between Minecraft versions -----------

    //? if >=1.21.2 {
    /*private static int pixel(NativeImage image, int x, int y) {
        return image.getPixel(x, y);
    }

    private static void setPixel(NativeImage image, int x, int y, int color) {
        image.setPixel(x, y, color);
    }
    *///?} else {
    private static int pixel(NativeImage image, int x, int y) {
        return swapRedAndBlue(image.getPixelRGBA(x, y));
    }

    private static void setPixel(NativeImage image, int x, int y, int color) {
        image.setPixelRGBA(x, y, swapRedAndBlue(color));
    }

    private static int swapRedAndBlue(int color) {
        return color & 0xFF00FF00 | color >> 16 & 255 | (color & 255) << 16;
    }
    //?}

    /** The pixels of a texture that is not a file, such as a downloaded skin. Returns null if they are out of reach. */
    //? if >=26.4 {
    /*private static NativeImage copyOfLoaded(ResourceLocation id) {
        return null;
    }
    *///?} elif >=1.21.2 {
    /*private static NativeImage copyOfLoaded(ResourceLocation id) {
        NativeImage pixels = Minecraft.getInstance().getTextureManager().getTexture(id) instanceof DynamicTexture texture ? texture.getPixels() : null;
        return pixels == null ? null : pixels.mappedCopy(color -> color);
    }
    *///?} else {
    private static NativeImage copyOfLoaded(ResourceLocation id) {
        Minecraft.getInstance().getTextureManager().getTexture(id).bind();
        int width = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
        int height = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0) {
            return null;
        }
        NativeImage image = new NativeImage(width, height, false);
        image.downloadTexture(0, false);
        return image;
    }
    //?}

    //? if >=26.4 {
    /*private static final Map<ResourceLocation, net.minecraft.client.renderer.texture.TextureResources> RESOURCES = new HashMap<>();

    private static void register(ResourceLocation id, NativeImage image) {
        try (image) {
            var texture = net.minecraft.client.renderer.texture.TextureResources.from2dImage(id::toString, image);
            RESOURCES.put(id, texture);
            Minecraft.getInstance().getTextureManager().registerProvider(id, new net.minecraft.client.renderer.texture.ExternalTextureProvider(texture));
        }
    }

    private static void release(ResourceLocation id) {
        Minecraft.getInstance().getTextureManager().release(id);
        var texture = RESOURCES.remove(id);
        if (texture != null) {
            texture.close();
        }
    }
    *///?} else {
    private static void register(ResourceLocation id, NativeImage image) {
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(/*? if >=1.21.5 {*//*id::toString, *//*?}*/image));
    }

    private static void release(ResourceLocation id) {
        Minecraft.getInstance().getTextureManager().release(id);
    }
    //?}
}
