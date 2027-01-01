package com.isensehostility.departeddelight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Server-side balance settings, stored in config/departeddelight.json. */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance = new ModConfig();

    /** Nights a keepsake rests after a visit. */
    public int restNights = 3;
    /** Length of a visit when the dish was the right type but not the favorite, in seconds. */
    public int shortVisitSeconds = 180;
    /** Lit candles needed near the table for a stronger gift. */
    public int candlesForHonor = 4;
    /** Whether serving the wrong type of food attracts a hungry spirit. */
    public boolean hungrySpirits = true;
    /** Whether hungry spirits may take food from containers. Also needs the mobGriefing game rule. */
    public boolean spiritsStealFood = true;
    /** Whether feast blocks call guests on a full moon. */
    public boolean feastNight = true;
    /** Distance in blocks at which a table notices a feast. */
    public int feastRadius = 8;
    /** Distance in blocks a guardian ghost protects. */
    public int guardRadius = 16;
    /** Distance in blocks a farmer ghost works. */
    public int farmRadius = 8;
    /** Whether players leave a locket behind when they die. */
    public boolean playerKeepsakes = true;
    /** Smallest amount of lost experience worth a locket. */
    public int minimumLostExperience = 50;
    /** Share of lost experience your own ghost returns. */
    public double experienceReturned = 0.5;
    /** Share of lost experience your own ghost returns with candles lit. */
    public double experienceReturnedHonored = 0.8;
    /** Whether villagers only leave a keepsake if somebody has fed them. */
    public boolean villagersNeedFeeding = true;

    public static ModConfig get() {
        return instance;
    }

    static void load(Path directory) {
        Path file = directory.resolve(DepartedDelight.MOD_ID + ".json");
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    instance = loaded.clamped();
                }
            } catch (Exception e) {
                // Keep the broken file so the player can fix it.
                DepartedDelight.LOGGER.error("Could not read {}, using default settings", file, e);
                return;
            }
        }
        try {
            Files.createDirectories(directory);
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(instance, writer);
            }
        } catch (Exception e) {
            DepartedDelight.LOGGER.error("Could not write {}", file, e);
        }
    }

    private ModConfig clamped() {
        restNights = clamp(restNights, 0, 100);
        shortVisitSeconds = clamp(shortVisitSeconds, 10, 600);
        candlesForHonor = clamp(candlesForHonor, 0, 64);
        feastRadius = clamp(feastRadius, 1, 16);
        guardRadius = clamp(guardRadius, 4, 32);
        farmRadius = clamp(farmRadius, 2, 16);
        minimumLostExperience = Math.max(1, minimumLostExperience);
        experienceReturned = Math.max(0.0, Math.min(1.0, experienceReturned));
        experienceReturnedHonored = Math.max(0.0, Math.min(1.0, experienceReturnedHonored));
        return this;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
