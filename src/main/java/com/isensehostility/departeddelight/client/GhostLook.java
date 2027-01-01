package com.isensehostility.departeddelight.client;

import net.minecraft.resources.ResourceLocation;

/** What a ghost is drawn with: a repainted, see-through texture that gives off its own light. */
public record GhostLook(ResourceLocation texture, int color) {
    public static final int FULL_BRIGHT = 0xF000F0;
    private static final int WHITE = 0xFFFFFF;
    /** For textures that cannot be repainted. */
    private static final int TEAL = 0x73F2FF;
    private static final int BODY_ALPHA = 0xB8000000;
    private static final int KEEPSAKE_ALPHA = 0xE6000000;

    /** The look of the creature being drawn right now, or null if it is not a ghost. Only used on the render thread. */
    public static GhostLook current;

    /** Chooses the look for a body, or something worn on it. */
    public static GhostLook of(ResourceLocation texture, int color) {
        if ((color & WHITE) != WHITE) {
            // Dyed things, such as a collar, keep their color. That is how you recognize a pet.
            return new GhostLook(texture, KEEPSAKE_ALPHA | color & WHITE);
        }
        ResourceLocation repainted = GhostTextures.get(texture);
        return repainted == null ? new GhostLook(texture, BODY_ALPHA | TEAL) : new GhostLook(repainted, -1);
    }

    public float red() {
        return (color >> 16 & 255) / 255.0F;
    }

    public float green() {
        return (color >> 8 & 255) / 255.0F;
    }

    public float blue() {
        return (color & 255) / 255.0F;
    }

    public float alpha() {
        return (color >>> 24) / 255.0F;
    }

    //? if >=26.3 {
    /*public net.minecraft.client.renderer.rendertype.RenderType renderType() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCull(texture);
    }
    *///?} elif >=1.21.9 {
    /*public net.minecraft.client.renderer.rendertype.RenderType renderType() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCullItemTarget(texture);
    }
    *///?} else {
    public net.minecraft.client.renderer.RenderType renderType() {
        return net.minecraft.client.renderer.RenderType.itemEntityTranslucentCull(texture);
    }
    //?}

    /** Added to Minecraft's render states, which no longer know their entity. */
    public interface State {
        void departeddelight$setGhost(boolean ghost);

        boolean departeddelight$isGhost();
    }

    public static boolean isGhost(Object state) {
        return state instanceof State ghost && ghost.departeddelight$isGhost();
    }
}
