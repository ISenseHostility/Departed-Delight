package com.isensehostility.departeddelight.devtest;

import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.guest.*;
import com.isensehostility.departeddelight.item.RecipeJournalItem;
import com.isensehostility.departeddelight.registry.*;
import com.isensehostility.departeddelight.table.MemorialTableBlockEntity;
import com.isensehostility.departeddelight.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.block.Block;

import java.io.File;
import java.lang.reflect.Field;
import java.util.*;
import java.util.function.*;

/** Dev-only screenshot tour. Never part of the real project. */
public final class Shots {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ArrayDeque<Object[]> STEPS = new ArrayDeque<>();
    private static int wait = 0;
    private static boolean started, creating;
    private static final String MODE = System.getenv().getOrDefault("SHOTS", "tour");

    static void step(int waitAfter, Runnable r) { STEPS.add(new Object[]{waitAfter, r}); }

    public static void tick() {
        try { tick0(); } catch (Throwable t) { t.printStackTrace(); log("FAILED " + t); MC.stop(); }
    }

    static void log(String s) { System.out.println("[SHOTS] " + s); }

    static boolean watch; static int eating, cooled;
    private static void tick0() throws Exception {
        if (watch && MC.player != null) { if (MC.player.isUsingItem()) eating++; if (Compat.onCooldown(MC.player, MC.player.getMainHandItem())) cooled++; }
        if (MODE.equals("off")) return;
        if (!creating) {
            if (screen() instanceof TitleScreen && overlayGone()) { creating = true; log("title screen reached"); createWorld(); }
            else if (screen() != null && !(screen() instanceof TitleScreen) && overlayGone() && MC.level == null) { log("screen " + screen().getClass().getName()); setScreen(new TitleScreen()); }
            return;
        }
        if (MC.player == null || MC.level == null || server() == null || level() == null || serverPlayer() == null) return;
        if (!started) { started = true; log("world joined"); wait = 60; script(); return; }
        if (wait-- > 0) return;
        Object[] s = STEPS.poll();
        if (s == null) { log("done"); MC.stop(); return; }
        ((Runnable) s[1]).run();
        wait = (Integer) s[0];
    }

//? if >=26.3 {
/*    static Screen screen() { return MC.gui.screen(); }
    static void setScreen(Screen s) { MC.gui.setScreen(s); }
    static boolean overlayGone() { return MC.gui.overlay() == null; }
*///?} else {
    static Screen screen() { return MC.screen; }
    static void setScreen(Screen s) { MC.setScreen(s); }
    static boolean overlayGone() { return MC.getOverlay() == null; }
//?}
    static net.minecraft.server.MinecraftServer server() { return MC.getSingleplayerServer(); }
    static ServerLevel level() { return server().overworld(); }
    static ServerPlayer serverPlayer() { return server().getPlayerList().getPlayer(MC.player.getUUID()); }

    //? if >=26.1 {
    /*private static void createWorld() {
        var settings = new net.minecraft.world.level.LevelSettings("shots", net.minecraft.world.level.GameType.CREATIVE,
                new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.NORMAL, false, false), true, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
        MC.createWorldOpenFlows().createFreshLevel("shots" + System.currentTimeMillis() % 100000, settings, new WorldOptions(1L, false, false),
                r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
    *///?}
    //? if =1.21.1 {
    private static void createWorld() {
        var rules = new net.minecraft.world.level.GameRules();
        var settings = new net.minecraft.world.level.LevelSettings("shots", net.minecraft.world.level.GameType.CREATIVE, false,
                net.minecraft.world.Difficulty.NORMAL, true, rules, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
        MC.createWorldOpenFlows().createFreshLevel("shots" + System.currentTimeMillis() % 100000, settings, new WorldOptions(1L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
    //?}
    //? if <1.21 {
    /*    private static void createWorld() {
        var rules = new net.minecraft.world.level.GameRules();
        var settings = new net.minecraft.world.level.LevelSettings("shots", net.minecraft.world.level.GameType.CREATIVE, false,
                net.minecraft.world.Difficulty.NORMAL, true, rules, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
MC.createWorldOpenFlows().createFreshLevel("shots" + System.currentTimeMillis() % 100000, settings, new WorldOptions(1L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }
    *///?}

    // --- helpers ---
    static void srv(Runnable r) { server().execute(() -> { try { r.run(); } catch (Throwable t) { t.printStackTrace(); log("FAILED server " + t); } }); }
    static void cmd(String... cs) {
        srv(() -> { for (String c : cs) server().getCommands().performPrefixedCommand(source(serverPlayer().createCommandSourceStack()), c); });
    }
    static net.minecraft.commands.CommandSourceStack source(net.minecraft.commands.CommandSourceStack s) {
//? if >=26.1 {
/*        return s.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER);
*///?} else {
        return s.withPermission(4);
//?}
    }
    static void cam(double x, double y, double z, double yaw, double pitch) {
        cmd("tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
    }
    /** Looks from one point at another. */
    static void look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
        cam(x, y, z, Math.toDegrees(Math.atan2(-dx, dz)), Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }
    static void shot(String name) {
        File f = new File(MC.gameDirectory, "screenshots/" + name + ".png"); f.delete();
        //? if >=26.3 {
        /*Screenshot.grab(MC.gameDirectory, name + ".png", MC.gameRenderer.mainRenderTarget(), 1, c -> {});
        *///?} elif >=26.1 {
        /*Screenshot.grab(MC.gameDirectory, name + ".png", MC.getMainRenderTarget(), 1, c -> {});
        *///?} else {
        Screenshot.grab(MC.gameDirectory, name + ".png", MC.getMainRenderTarget(), c -> {});
        //?}
        log("shot " + name);
    }
//? if >=26.3 {
/*    static void hud(boolean on) { if (MC.gui.hud.isHidden() == on) MC.gui.hud.toggle(); }
*///?} else {
    static void hud(boolean on) { MC.options.hideGui = !on; }
//?}

    //? if =1.21.1
    public static net.minecraft.world.phys.Vec3 cameraOffset() { return Gallery.offset; }
    static Entity make(String nbt) {
        try { CompoundTag t = parse(nbt); return Compat.load(t, level()); } catch (Exception e) { throw new RuntimeException(nbt, e); }
    }
    static CompoundTag parse(String s) throws Exception {
        //? if >=1.21.5 {
        /*return TagParser.parseCompoundFully(s);
        *///?} else {
        return TagParser.parseTag(s);
        //?}
    }
    static String owner() {
        UUID u = MC.player.getUUID(); long m = u.getMostSignificantBits(), l = u.getLeastSignificantBits();
        return "Owner:[I;" + (int) (m >> 32) + "," + (int) m + "," + (int) (l >> 32) + "," + (int) l + "]";
    }
    static void pose(LivingEntity e, double x, double y, double z, float yaw) {
        Compat.moveTo(e, x, y, z, yaw); e.yBodyRot = yaw; e.yBodyRotO = yaw; e.setYHeadRot(yaw);
        if (e instanceof Mob m) m.setNoAi(true);
    }
    static LivingEntity living(String nbt, String name, double x, double y, double z, float yaw) {
        LivingEntity e = (LivingEntity) make(nbt);
        if (name != null) e.setCustomName(Component.literal(name));
        pose(e, x, y, z, yaw); level().addFreshEntity(e); return e;
    }
    static ItemStack keepsake(String nbt, String name) {
        LivingEntity e = (LivingEntity) make(nbt);
        if (name != null) e.setCustomName(Component.literal(name));
        GuestNotes n = GuestNotes.of(e); n.put(GuestNotes.FED, true); n.save(e);
        return Keepsake.of(level(), e);
    }
    static LivingEntity ghost(String nbt, String name, double x, double y, double z, float yaw, boolean honored) {
        ItemStack k = keepsake(nbt, name);
        if (k.isEmpty()) throw new RuntimeException("no keepsake for " + nbt);
        LivingEntity g = Ghosts.summon(level(), BlockPos.containing(x, y, z), Keepsake.read(k), true, honored);
        pose(g, x, y, z, yaw); return g;
    }
    static void table(int x, int y, int z, String facing, ItemStack keepsake, ItemStack dish) {
        BlockPos p = new BlockPos(x, y, z);
        server().getCommands().performPrefixedCommand(source(server().createCommandSourceStack()).withSuppressedOutput(), "setblock " + x + " " + y + " " + z + " departeddelight:memorial_table[facing=" + facing + "]");
        var be = (MemorialTableBlockEntity) level().getBlockEntity(p);
        set(be, "keepsake", keepsake.copy()); set(be, "dish", dish.copy());
        be.setChanged(); level().sendBlockUpdated(p, be.getBlockState(), be.getBlockState(), Block.UPDATE_ALL);
    }
    static void set(Object o, String f, Object v) {
        Class<?> c = o.getClass();
        while (c != null) { try { Field x = c.getDeclaredField(f); x.setAccessible(true); x.set(o, v); return; } catch (NoSuchFieldException e) { c = c.getSuperclass(); } catch (Exception e) { throw new RuntimeException(e); } }
        throw new RuntimeException("no field " + f + " in " + o.getClass());
    }
    static ItemStack item(String id) { Item i = Compat.item(id); if (i == null) { log("missing item " + id); i = Items.RABBIT_STEW; } return new ItemStack(i); }
    static void kill() { cmd("kill @e[type=!player]"); }
    static void mouse(int guiX, int guiY) {
        double s = MC.getWindow().getScreenWidth() / (double) MC.getWindow().getGuiScaledWidth();
        set(MC.mouseHandler, "xpos", guiX * s); set(MC.mouseHandler, "ypos", guiY * s);
    }

    static final String WOLF = "{id:\"minecraft:wolf\",CollarColor:14b,%s}", CAT = "{id:\"minecraft:cat\",CollarColor:1b,variant:\"minecraft:black\",%s}",
            HORSE = "{id:\"minecraft:horse\",Tame:1b,Variant:1,%s}", SADDLED = "{id:\"minecraft:horse\",Tame:1b,Variant:1,SaddleItem:{id:\"minecraft:saddle\",Count:1b,count:1},equipment:{saddle:{id:\"minecraft:saddle\",count:1}},%s}",
            FARMER = "{id:\"minecraft:villager\",VillagerData:{profession:\"minecraft:farmer\",level:2,type:\"minecraft:plains\"}}",
            LIBRARIAN = "{id:\"minecraft:villager\",VillagerData:{profession:\"minecraft:librarian\",level:3,type:\"minecraft:plains\"}}",
            PARROT = "{id:\"minecraft:parrot\",Variant:0,%s}", LLAMA = "{id:\"minecraft:llama\",Tame:1b,Variant:0,%s}";
    static String o(String s) { return String.format(s, owner()); }

    static void script() {
        step(20, () -> { hud(false);
            cmd(
//? if >=26.1 {
/*"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule mob_drops false", "gamerule send_command_feedback false",
*///?} else {
"gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobLoot false", "gamerule sendCommandFeedback false",
//?}

                "gamemode spectator", "time set 6000", "weather clear", "xp add @s 30 levels"); kill(); });
        
        //? if =1.21.1
        if (MODE.equals("gallery")) { Gallery.script(); return; }
        // tables
        step(10, () -> srv(() -> {
            ItemStack collar = keepsake(o(WOLF), "Rex"), bell = keepsake(o(CAT), "Luna"), tag = keepsake(o(HORSE), "Star"), apron = keepsake(FARMER, null);
            table(0, -60, 0, "north", collar, item("farmersdelight:beef_stew"));
            table(3, -60, 0, "east", bell, item("farmersdelight:grilled_salmon"));
            table(6, -60, 0, "south", tag, item("farmersdelight:apple_cider"));
            table(9, -60, 0, "west", apron, item("farmersdelight:hamburger"));
            table(0, -60, 4, "north", ItemStack.EMPTY, ItemStack.EMPTY);
            table(3, -60, 4, "north", collar, ItemStack.EMPTY);
            table(6, -60, 4, "north", ItemStack.EMPTY, item("minecraft:cake"));
            table(9, -60, 4, "north", Keepsake.ofPlayer(level(), serverPlayer()), item("minecraft:bread"));
        }));
        step(80, () -> look(5, -56.5, -4.5, 5, -59.5, 1));
        step(5, () -> shot("t1_all"));
        step(30, () -> look(0.5, -59.6, -1.6, 0.5, -59.3, 0.5)); step(5, () -> shot("t2_north_front"));
        step(30, () -> look(2.0, -59.3, -1.2, 0.5, -59.4, 0.5)); step(5, () -> shot("t3_north_corner"));
        step(30, () -> look(4.7, -59.3, 2.0, 3.5, -59.4, 0.5)); step(5, () -> shot("t4_east_corner"));
        step(30, () -> look(0.5, -59.4, 2.6, 0.5, -59.3, 4.5)); step(5, () -> shot("t5_empty"));
        step(30, () -> look(0.51, -59.0, 0.49, 0.5, -59.3, 0.5)); step(5, () -> shot("t6_top"));
        step(30, () -> look(1.9, -60.9, 0.5, 0.5, -59.7, 0.5)); step(5, () -> shot("t7_side_low"));
        step(30, () -> look(6.5, -59.4, 2.6, 6.5, -59.3, 4.5)); step(5, () -> shot("t8_cake"));
        step(30, () -> look(3.51, -59.0, 0.5, 3.5, -59.3, 0.5)); step(5, () -> shot("t9_top_east"));
        step(5, () -> { cam(0.5, -59.6, -1.8, 0, 20); }); step(20, () -> {}); step(3, () -> breakEffect(new BlockPos(0, -60, 0))); step(3, () -> shot("ta_particles"));
        // ghosts
        step(20, () -> { cmd("time set 18000", "fill -2 -60 -2 12 -59 6 air"); kill(); });
        step(10, () -> srv(() -> {
            double y = -60; int i = 0;
            String[] n = {o(WOLF), o(CAT), o(SADDLED), FARMER, LIBRARIAN, o(PARROT), o(LLAMA)};
            String[] names = {"Rex", null, null, null, null, null, null};
            for (String s : n) {
                double x = i * 2.2;
                living(s, names[i], x, y, 24.5, 180); ghost(s, names[i], x, y, 21.5, 180, i == 0); i++;
            }
            LivingEntity d = Ghosts.summon(level(), BlockPos.containing(-2.2, y, 21.5), Keepsake.read(Keepsake.ofPlayer(level(), serverPlayer())), true, false);
            pose(d, -2.2, y, 21.5, 180);
        }));
        step(60, () -> look(5.5, -59, 14, 5.5, -59.3, 22)); step(5, () -> shot("g1_all_night"));
        step(30, () -> look(1.0, -59.9, 18, 1.0, -59.5, 22)); step(5, () -> shot("g2_wolf_cat"));
        step(30, () -> look(7.6, -60.2, 17.3, 7.6, -59.2, 22)); step(5, () -> shot("g3_villagers"));
        step(30, () -> look(4.4, -60, 17.0, 4.4, -59.2, 22)); step(5, () -> shot("g4_horse"));
        step(30, () -> look(-2.2, -60, 18.2, -2.2, -59.1, 22)); step(5, () -> shot("g5_player"));
        step(30, () -> look(12, -60, 17.5, 12, -59.2, 22)); step(5, () -> shot("g6_parrot_llama"));
        step(30, () -> look(9.5, -60, 27.5, 7.6, -59.2, 21.5)); step(5, () -> shot("g7_behind_overlap"));
        step(30, () -> look(1.9, -59.8, 18.9, 4.4, -58.9, 21.5)); step(5, () -> shot("ga_horse_side"));
        step(30, () -> look(11, -60, 19.8, 11, -59.2, 21.5)); step(5, () -> shot("gb_parrot_close"));
        step(5, () -> { hud(true); clearToasts(); }); step(30, () -> look(-2.2, -60, 18.9, -2.2, -59.2, 21.5)); step(5, () -> shot("gc_names"));
        step(5, () -> hud(false));
        step(4, () -> srv(() -> { for (Entity e : level().getAllEntities()) if (e instanceof LivingEntity l && !(e instanceof net.minecraft.world.entity.player.Player)) level().broadcastDamageEvent(l, level().damageSources().generic()); }));
        step(5, () -> shot("gd_hurt"));
        step(20, () -> cmd("fill -4 -60 27 16 -56 27 minecraft:bookshelf", "fill 6 -60 19 16 -58 19 minecraft:light_blue_stained_glass", "fill -4 -60 18 4 -60 19 minecraft:water"));
        step(30, () -> look(5.5, -59, 14, 5.5, -59.3, 22)); step(5, () -> shot("g9_water_glass_front"));
        step(10, () -> { cmd("fill -4 -60 18 16 -56 20 minecraft:air", "fill -4 -60 27 16 -56 27 minecraft:air"); kill(); });
        step(10, () -> srv(() -> {
            String arm = "{id:\"minecraft:horse\",Tame:1b,Variant:1026,SaddleItem:{id:\"minecraft:saddle\",Count:1b,count:1},ArmorItem:{id:\"minecraft:diamond_horse_armor\",Count:1b,count:1},body_armor_item:{id:\"minecraft:diamond_horse_armor\",count:1},equipment:{saddle:{id:\"minecraft:saddle\",count:1},body:{id:\"minecraft:diamond_horse_armor\",count:1}},%s}";
            living(o(arm), null, 0, -60, 24.5, 120); ghost(o(arm), null, 0, -60, 21.5, 120, false);
            String don = "{id:\"minecraft:donkey\",Tame:1b,ChestedHorse:1b,%s}";
            living(o(don), null, 3, -60, 24.5, 120); ghost(o(don), null, 3, -60, 21.5, 120, false);
            String wolf = "{id:\"minecraft:wolf\",CollarColor:3b,variant:\"minecraft:ashen\",Sitting:1b,%s}";
            living(o(wolf), null, 5.5, -60, 24.5, 150); ghost(o(wolf), null, 5.5, -60, 21.5, 150, false);
            String ws = "{id:\"minecraft:cat\",CollarColor:4b,variant:\"minecraft:white\",Sitting:1b,%s}";
            living(o(ws), null, 7, -60, 24.5, 150); ghost(o(ws), null, 7, -60, 21.5, 150, false);
            for (int i = 0; i < 2; i++) { String baby = "{id:\"minecraft:villager\",Age:-20000}"; living(baby, null, 8.5, -60, 24.5, 180); break; }
        }));
        step(40, () -> look(3.7, -59.3, 16.3, 3.7, -59.3, 22)); step(5, () -> shot("ge_armor_chest"));
        step(10, () -> kill());
        // hungry spirit
        step(10, () -> srv(() -> {
            HungrySpirit a = new HungrySpirit(ModEntities.hungrySpirit(), level()); pose(a, 0, -59.5, 21.5, 180); level().addFreshEntity(a);
            HungrySpirit b = new HungrySpirit(ModEntities.hungrySpirit(), level()); pose(b, 1.5, -59.5, 21.5, 180); b.setItemSlot(EquipmentSlot.MAINHAND, item("farmersdelight:hamburger")); level().addFreshEntity(b);
            HungrySpirit c = new HungrySpirit(ModEntities.hungrySpirit(), level()); pose(c, 3, -59.5, 21.5, 0); level().addFreshEntity(c);
            living("{id:\"minecraft:vex\"}", null, 4.5, -59.5, 21.5, 180);
        }));
        step(40, () -> look(2.2, -60.3, 18.6, 2.2, -59.1, 21.5)); step(5, () -> shot("s1_spirit_night"));
        step(10, () -> cmd("time set 6000"));
        step(30, () -> look(0.7, -60.3, 19.6, 0.7, -59.1, 21.5)); step(5, () -> shot("s2_spirit_day"));
        // tasting: hold sneak and use on a pet, hungry, in survival
        step(20, () -> { kill(); hud(true); cmd("gamemode survival", "clear @s"); clearToasts(); });
        step(30, () -> srv(() -> {
            living(o(WOLF), "Rex", 20.5, -60, 2.5, 180); serverPlayer().getFoodData().setFoodLevel(8);
            serverPlayer().getInventory().setItem(0, item("farmersdelight:hamburger").copyWithCount(16)); serverPlayer().getInventory().setChanged();
        }));
        step(30, () -> { mc_slot(0); look(20.5, -60, 0.6, 20.5, -59.5, 2.5); });
        step(10, () -> MC.options.keyShift.setDown(true));
        step(3, () -> { eating = 0; cooled = 0; watch = true; log("tasting before: " + MC.player.getMainHandItem() + " target " + (MC.hitResult instanceof net.minecraft.world.phys.EntityHitResult h ? h.getEntity().getName().getString() : "none")); MC.options.keyUse.setDown(true); });
        step(2, () -> shot("h1_cooldown"));
        step(70, () -> {});
        step(5, () -> { watch = false; log("tasting after ~75 ticks: " + MC.player.getMainHandItem() + ", ticks eating " + eating + ", ticks on cooldown " + cooled + ", food " + MC.player.getFoodData().getFoodLevel()); shot("h2_held"); });
        step(10, () -> { MC.options.keyUse.setDown(false); MC.options.keyShift.setDown(false); });
        // GUI
        step(20, () -> { kill(); cmd("gamemode creative", "clear @s"); hud(true); });
        step(20, () -> srv(() -> {
            var inv = serverPlayer().getInventory(); inv.clearContent();
            ItemStack[] st = {new ItemStack(ModItems.MEMORIAL_TABLE), new ItemStack(ModItems.RECIPE_JOURNAL), keepsake(o(WOLF), "Rex"), keepsake(o(CAT), null), keepsake(o(HORSE), "Star"), keepsake(FARMER, null),
                Keepsake.ofPlayer(level(), serverPlayer()), new ItemStack(ModItems.HUNGRY_SPIRIT_SPAWN_EGG), new ItemStack(ModItems.COLLAR)};
            for (int i = 0; i < 9; i++) inv.setItem(i, st[i]);
            // journal
            GuestNotes n = GuestNotes.of(make(o(WOLF))); n.put(GuestNotes.GUEST, "a");
            Guests.setFavorite(level(), n, item("farmersdelight:beef_stew").getItem());
            for (int i = 0; i < 2; i++) { Component m = Guests.revealClue(level(), n, Component.literal("Rex")); log("clue: " + m.getString()); }
            RecipeJournalItem.record(serverPlayer(), Component.literal("Rex"), n, Guests.knownClues(level(), n));
            GuestNotes v = new GuestNotes(); v.put(GuestNotes.GUEST, "b"); Guests.setFavorite(level(), v, item("farmersdelight:shepherds_pie").getItem());
            v.ruleOut(FoodType.DRINKS); v.ruleOut(FoodType.SWEETS); RecipeJournalItem.record(serverPlayer(), Component.translatable("entity.minecraft.villager.farmer"), v, List.of());
            GuestNotes q = new GuestNotes(); q.put(GuestNotes.GUEST, "c"); Guests.setFavorite(level(), q, item("farmersdelight:shepherds_pie").getItem());
            int guard = 0; while (!q.has(GuestNotes.FAVORITE_KNOWN) && guard++ < 12) { Component m = Guests.revealClue(level(), q, Component.literal("Librarian")); log("clue: " + m.getString());
                if (!q.has(GuestNotes.FAVORITE_KNOWN)) { RecipeJournalItem.record(serverPlayer(), Component.literal("Long list"), q, Guests.knownClues(level(), q)); } }
            q.put(GuestNotes.GUEST, "d"); RecipeJournalItem.record(serverPlayer(), Component.literal("Luna"), q, Guests.knownClues(level(), q));
            inv.setChanged();
        }));
        step(20, () -> { cam(0, -58, 10, 0, 10); mc_slot(0); }); step(20, () -> shot("i1_table_hand"));
        step(20, () -> mc_slot(1)); step(5, () -> shot("i2_journal_hand"));
        step(20, () -> mc_slot(7)); step(5, () -> shot("i3_egg_hand"));
        step(20, () -> { mc_slot(1); MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); }); step(5, () -> shot("i4_third_person"));
        step(10, () -> MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        step(10, () -> { widths(); });
        step(20, () -> { MC.player.getInventory().setChanged(); setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(MC.player)); });
        step(20, () -> creative());
        step(5, () -> shot("u1_creative"));
        for (int i = 0; i < 9; i++) { int k = i; step(8, () -> hover(k)); step(3, () -> shot("u2_tip" + k)); }
        step(10, () -> { setScreen(null); ModItems.RECIPE_JOURNAL.use(MC.level, MC.player, InteractionHand.MAIN_HAND); });
        for (int i = 0; i < 6; i++) { int k = i; step(8, () -> { if (screen() instanceof BookViewScreen b) { log("page " + k + " " + b.setPage(k)); } else log("no book screen: " + screen()); }); step(3, () -> shot("u3_page" + k)); }
        step(20, () -> { setScreen(null); cmd("advancement grant @s everything"); });
        step(20, () -> cmd("advancement revoke @s everything", "advancement grant @s from departeddelight:root"));
        step(10, () -> { clearToasts(); advancements(); }); step(5, () -> shot("u4_advancements"));
        step(10, () -> modList()); step(20, () -> selectMod()); step(20, () -> shot("u7_modlist"));
        step(20, () -> setScreen(null));
        step(10, () -> shot("u5_toast"));
        step(5, () -> { clearToasts(); actionBar(Component.translatable("departeddelight.visit.honored", "Rex", Component.translatable("departeddelight.gift.farm"))); });
        step(5, () -> shot("u6_actionbar"));
    }

    static void clearToasts() {
        //? if >=26.3 {
        /*MC.gui.toastManager().clear(); MC.gui.hud.getChat().clearMessages(true);
        *///?} elif >=26.1 {
        /*MC.getToastManager().clear(); MC.gui.getChat().clearMessages(true);
        *///?} else {
        MC.getToasts().clear(); MC.gui.getChat().clearMessages(true);
        //?}
    }
    static void breakEffect(BlockPos p) {
//? if >=26.1 {
/*        MC.level.addDestroyBlockEffect(p, MC.level.getBlockState(p));
*///?} else {
        MC.particleEngine.destroy(p, MC.level.getBlockState(p));
//?}
    }
    static void actionBar(Component c) {
//? if >=26.1 {
/*        MC.player.sendOverlayMessage(c);
*///?} else {
        MC.player.displayClientMessage(c, true);
//?}
    }
    static void mc_slot(int i) {
        //? if >=1.21.5 {
        /*MC.player.getInventory().setSelectedSlot(i);
        *///?} else {
        MC.player.getInventory().selected = i;
        //?}
    }

    static void modList() {
        for (String c : new String[]{"net.neoforged.neoforge.client.gui.modlist.ModListScreen", "net.neoforged.neoforge.client.gui.ModListScreen", "net.minecraftforge.client.gui.ModListScreen"}) {
            try {
                Class<?> k = Class.forName(c); Screen s;
                try { s = (Screen) k.getMethod("create", Screen.class).invoke(null, screen()); } catch (NoSuchMethodException e) { s = (Screen) k.getConstructor(Screen.class).newInstance(screen()); }
                setScreen(s); log("mod list " + c); return;
            } catch (ClassNotFoundException e) { /* next */ } catch (Exception e) { log("FAILED mod list " + e); return; }
        }
        log("no mod list on this loader");
    }
    static void selectMod() {
        Screen s = screen(); if (s == null || !s.getClass().getSimpleName().equals("ModListScreen")) return;
        try {
            for (var f : s.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                if (!(f.get(s) instanceof net.minecraft.client.gui.components.ObjectSelectionList<?> list)) continue;
                for (Object e : list.children()) {
                    if (!((net.minecraft.client.gui.components.ObjectSelectionList.Entry<?>) e).getNarration().getString().contains("Departed Delight")) continue;
                    for (var m : list.getClass().getMethods()) if (m.getName().equals("setSelected") && !m.isBridge()) { m.setAccessible(true); m.invoke(list, e); }
                    for (var m : s.getClass().getMethods()) if (m.getName().equals("setSelected")) { m.setAccessible(true); m.invoke(s, e); }
                    log("selected our mod in the list"); return;
                }
            }
            log("FAILED our mod is not in the list");
        } catch (Exception e) { log("FAILED select mod " + e); }
    }
    static void creative() {
        CreativeModeInventoryScreen s = new CreativeModeInventoryScreen(MC.player, MC.player.connection.enabledFeatures(), false); setScreen(s);
        try { for (int i = 0; i < 1; i++) s.getClass().getMethod("switchToNextPage").invoke(s); log("switched tab page"); } catch (Exception e) { log("no tab pages to switch: " + e.getClass().getSimpleName()); }
        try { // NeoForge 26.3 and later
            var f = CreativeModeInventoryScreen.class.getDeclaredField("pages"); f.setAccessible(true); Object pages = f.get(s);
            for (var m : pages.getClass().getDeclaredMethods()) if (m.getName().equals("incrementPage")) { m.setAccessible(true); m.invoke(pages, (Object) null); log("incremented tab page"); }
        } catch (Exception e) { log("no page manager: " + e.getClass().getSimpleName()); }
        try {
            for (var t : net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB) {
                if (t.getDisplayName().getString().equals("Departed Delight")) {
                    for (var m : CreativeModeInventoryScreen.class.getDeclaredMethods()) if (m.getName().equals("selectTab")) { m.setAccessible(true); m.invoke(s, t); }
                    log("tab items " + t.getDisplayItems().size());
                }
            }
        } catch (Exception e) { throw new RuntimeException(e); }
    }
    static void hover(int i) {
        int left = (screen().width - 195) / 2, top = (screen().height - 136) / 2;
        mouse(left + 9 + i * 18 + 8, top + 112 + 8);
    }
    static void advancements() {
        var ca = MC.player.connection.getAdvancements();
        //? if >=1.21 {
        setScreen(new AdvancementsScreen(ca));
        var h = ca.get(com.isensehostility.departeddelight.DepartedDelight.id("root"));
        ca.setSelectedTab(h, true);
        //?} else {
        /*setScreen(new AdvancementsScreen(ca));
        ca.setSelectedTab(ca.getAdvancements().get(com.isensehostility.departeddelight.DepartedDelight.id("root")), true);
        *///?}
    }

    /** Logs every action bar message that would not fit on a 427 pixel wide screen. */
    static void widths() {
        String[] keys = {"taste.favorite", "taste.clue", "taste.right_type", "taste.revealed", "taste.wrong_type", "table.needs_keepsake", "table.no_nights", "table.resting", "table.needs_dish", "table.wait_for_night",
                "table.on_the_way", "visit.goodbye", "visit.touch", "visit.lost", "visit.hungry_spirit", "visit.nobody", "spirit.fed"};
        String[][] a = {{"Librarian", "Roasted Mutton Chops"}, {"Librarian", "snacks", "Brown Mushroom"}, {"Librarian", "snacks"}, {"Librarian", "Roasted Mutton Chops"}, {"Librarian", "snacks"}, {}, {}, {"Librarian", "3"}, {"Librarian"}, {"Librarian"}, {"Librarian"},
                {"Librarian"}, {"Librarian"}, {"Librarian"}, {"Librarian"}, {"Librarian"}, {}};
        for (int i = 0; i < keys.length; i++) width(Component.translatable("departeddelight." + keys[i], (Object[]) a[i]));
        for (Gift g : Gift.values()) for (String k : new String[]{"welcome", "honored"}) width(Component.translatable("departeddelight.visit." + k, "Librarian", g.description()));
    }
    static void width(Component c) { int w = MC.font.width(c); log((w > 400 ? "WIDE " : "ok ") + w + " " + c.getString()); }
}
