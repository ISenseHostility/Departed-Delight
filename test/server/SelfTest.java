package com.isensehostility.departeddelight;

import com.isensehostility.departeddelight.entity.DepartedPlayer;
import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.guest.*;
import com.isensehostility.departeddelight.item.KeepsakeItem;
import com.isensehostility.departeddelight.registry.*;
import com.isensehostility.departeddelight.table.MemorialTableBlockEntity;
import com.isensehostility.departeddelight.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.ShoulderRidingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Test only. Never part of the real jar. */
public final class SelfTest {
    static MinecraftServer server;
    static ServerLevel level;
    static ServerPlayer tester;
    static final Map<ServerPlayer, EmbeddedChannel> channels = new HashMap<>();
    static int passed, failed, skipped;
    static final int[] calmFor = {0};
    /** Set while the guard is drawn away on purpose. */
    static final boolean[] luring = {false};
    static boolean fd, blockInteractions;
    static net.minecraft.world.item.trading.MerchantOffers lastOffers;
    static final String STRANGER = "[I;1,2,3,4]";

    // ---- plumbing ----
    static void start() {
        Thread t = new Thread(SelfTest::main, "selftest");
        t.setDaemon(true);
        t.start();
    }

    static MinecraftServer findServer() {
        //? if fabric {
        /*Object game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance();
        return game instanceof MinecraftServer s ? s : null;
        *///?} elif neoforge {
        return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        //?} else {
        /*return net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        *///?}
    }

    static void out(String s) { System.out.println("SELFTEST " + s); }

    static void check(String name, boolean ok, Object detail) {
        if (ok) { passed++; out("PASS " + name + (detail == null ? "" : "  [" + detail + "]")); }
        else { failed++; out("FAIL " + name + "  [" + detail + "]"); }
    }

    static void check(String name, boolean ok) { check(name, ok, null); }

    static <T> T on(Supplier<T> s) { return server.submit(s).join(); }

    static void run(Runnable r) { server.submit(() -> { r.run(); return true; }).join(); }

    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }

    static void ticks(int n) {
        int end = server.getTickCount() + n;
        long stop = System.currentTimeMillis() + n * 100L + 30000;
        while (server.getTickCount() < end) {
            if (System.currentTimeMillis() > stop) throw new RuntimeException("server stopped ticking");
            sleep(5);
        }
    }

    static boolean until(int max, BooleanSupplier c) {
        for (int i = 0; i < max; i += 5) {
            if (on(c::getAsBoolean)) return true;
            ticks(5);
        }
        return on(c::getAsBoolean);
    }

    interface Body { void run() throws Exception; }

    static void test(String name, Body b) {
        out("---- " + name);
        try { b.run(); }
        catch (Throwable t) { failed++; out("FAIL " + name + " threw " + t); t.printStackTrace(System.out); }
    }

    static void cmd(String c) {
        run(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c));
    }

    static void rule(String old, String now, Object v) {
        //? if >=1.21.11 {
        /*cmd("gamerule " + now + " " + v);
        *///?} else {
        cmd("gamerule " + old + " " + v);
        //?}
    }

    static void time(long t) { cmd("time set " + t); ticks(2); }

    // ---- helpers ----
    static BlockPos site(int i) { return new BlockPos(i * 80, -60, 8); }

    static Item item(String id) {
        Item i = Compat.item(id.indexOf(':') < 0 ? "minecraft:" + id : id);
        if (i == null) throw new RuntimeException("no item " + id);
        return i;
    }

    static ItemStack stack(String id, int n) { return new ItemStack(item(id), n); }

    static CompoundTag nbt(String s) {
        try {
            //? if >=1.21.5 {
            /*return net.minecraft.nbt.TagParser.parseCompoundFully(s);
            *///?} else {
            return net.minecraft.nbt.TagParser.parseTag(s);
            //?}
        } catch (Exception e) { throw new RuntimeException(s, e); }
    }

    static LivingEntity make(String id, String data) {
        CompoundTag t = nbt("{" + data + "}");
        t.putString("id", "minecraft:" + id);
        Entity e = Compat.load(t, level);
        if (e == null) throw new RuntimeException("could not load " + id);
        return (LivingEntity) e;
    }

    static LivingEntity spawn(String id, String data, BlockPos pos) {
        LivingEntity e = make(id, data);
        Compat.moveTo(e, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0);
        if (!level.addFreshEntity(e)) throw new RuntimeException("not added " + id);
        return e;
    }

    static void favorite(LivingEntity e, String dish) {
        GuestNotes n = GuestNotes.of(e);
        n.put(GuestNotes.GUEST, e.getStringUUID());
        Guests.setFavorite(level, n, item(dish));
        n.put(GuestNotes.FED, true);
        n.save(e);
    }

    /** A keepsake made by the same method that runs on death. */
    static ItemStack keepsake(String id, String data, String dish) {
        LivingEntity e = make(id, data);
        Compat.moveTo(e, 0, -60, 0, 0);
        favorite(e, dish);
        ItemStack s = Keepsake.of(level, e);
        if (s.isEmpty()) throw new RuntimeException("no keepsake for " + id);
        return s;
    }

    /** The same account always has the same id, like on a real server. */
    static UUID account(String name) { return UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }

    static ServerPlayer join(String name) { return join(name, name); }

    static ServerPlayer join(String account, String name) {
        GameProfile profile = new GameProfile(account(account), name);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        //? if >=1.21 {
        net.minecraft.server.network.CommonListenerCookie cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
        ServerPlayer p = new ServerPlayer(server, level, profile, cookie.clientInformation());
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        //?} else {
        /*ServerPlayer p = new ServerPlayer(server, level, profile);
        server.getPlayerList().placeNewPlayer(connection, p);
        *///?}
        channels.put(p, channel);
        //? if >=1.21.4
        /*p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());*/
        return p;
    }

    static String describe(Component c) {
        if (c.getContents() instanceof TranslatableContents t) {
            StringBuilder b = new StringBuilder(t.getKey());
            for (Object a : t.getArgs()) b.append(" | ").append(a instanceof Component x ? describe(x) : a);
            return b.toString();
        }
        return c.getString();
    }

    /** All action bar messages since the last call. */
    static String messages(ServerPlayer p) {
        List<String> found = new ArrayList<>();
        for (Object o; (o = channels.get(p).readOutbound()) != null; ) {
            if (o instanceof ClientboundMerchantOffersPacket c && p == tester) lastOffers = c.getOffers();
            if (o instanceof ClientboundSystemChatPacket c && c.overlay()) found.add(describe(c.content()));
            //? if >=1.20.5 {
            if (o instanceof ClientboundSetActionBarTextPacket c) found.add(describe(c.text()));
            //?} else {
            /*if (o instanceof ClientboundSetActionBarTextPacket c) found.add(describe(c.getText()));
            *///?}
        }
        return String.join("; ", found);
    }

    /** Abilities, like creative mode, so that no monster targets the tester by accident. */
    static void safe(boolean on) { tester.getAbilities().invulnerable = on; }

    static void clearBowls() {
        for (int i = 0; i < tester.getInventory().getContainerSize(); i++)
            if (tester.getInventory().getItem(i).is(item("bowl"))) tester.getInventory().setItem(i, ItemStack.EMPTY);
    }

    static void tp(ServerPlayer p, double x, double y, double z) { p.teleportTo(x, y, z); }

    static InteractionResult interact(ServerPlayer p, Entity e, ItemStack held, boolean sneak) {
        // Nothing ticks a player without a real connection, so wait out the tasting cooldown by hand.
        for (int i = 0; i < 25; i++) p.getCooldowns().tick();
        return interactNow(p, e, held, sneak);
    }

    static InteractionResult interactNow(ServerPlayer p, Entity e, ItemStack held, boolean sneak) {
        p.setShiftKeyDown(sneak);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        //? if >=26.1 {
        /*InteractionResult r = p.interactOn(e, InteractionHand.MAIN_HAND, Vec3.ZERO);
        *///?} else {
        InteractionResult r = p.interactOn(e, InteractionHand.MAIN_HAND);
        //?}
        p.setShiftKeyDown(false);
        return r;
    }

    static InteractionResult use(ServerPlayer p, BlockPos pos, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p.gameMode.useItemOn(p, level, held, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.3, 0), Direction.UP, pos, false));
    }

    static MemorialTableBlockEntity table(int i) { return table(site(i)); }

    static MemorialTableBlockEntity table(BlockPos pos) { return (MemorialTableBlockEntity) level.getBlockEntity(pos); }

    static void build(int i) { cmd("setblock " + xyz(site(i)) + " departeddelight:memorial_table"); }

    static String xyz(BlockPos p) { return p.getX() + " " + p.getY() + " " + p.getZ(); }

    static void candles(int i) {
        BlockPos p = site(i);
        cmd("setblock " + xyz(p.offset(2, 0, 2)) + " minecraft:candle[candles=4,lit=true]");
    }

    static void serve(int i, ItemStack keepsake, String dish) {
        run(() -> {
            MemorialTableBlockEntity t = table(i);
            tp(tester, site(i).getX() + 0.5, -60, 12.5);
            if (!keepsake.isEmpty()) use(tester, site(i), keepsake);
            if (dish != null) use(tester, site(i), stack(dish, 1));
            tester.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (t.keepsake().isEmpty() || dish != null && t.dish().isEmpty()) throw new RuntimeException("table " + i + " not set");
        });
    }

    static String state(LivingEntity e) {
        if (e == null) return "not near the table";
        String nav = e instanceof Mob m ? ", navigating " + !m.getNavigation().isDone() + " path " + (m.getNavigation().getPath() == null ? "none" : m.getNavigation().getPath().getTarget() + " reaches " + m.getNavigation().getPath().canReach() + " stuck " + m.getNavigation().isStuck()) + " target " + m.getTarget() : "";
        return e.position() + ", age " + e.tickCount + ", removed " + e.isRemoved() + " " + e.getRemovalReason() + ", gift " + GuestNotes.of(e).get(GuestNotes.GIFT) + ", on ground " + e.onGround() + ", passenger " + e.isPassenger() + nav;
    }

    static LivingEntity ghost(int i) {
        List<LivingEntity> g = Ghosts.near(level, site(i), 24);
        return g.isEmpty() ? null : g.get(0);
    }

    static <T extends Entity> List<T> all(Class<T> c, BlockPos p, double r) { return level.getEntitiesOfClass(c, new AABB(p).inflate(r)); }

    static int drops(BlockPos p, double r, String id) {
        int n = 0;
        for (ItemEntity e : all(ItemEntity.class, p, r)) if (e.getItem().is(item(id))) n += e.getItem().getCount();
        return n;
    }

    static String dropsText(BlockPos p, double r) {
        StringJoiner j = new StringJoiner(", ");
        for (ItemEntity e : all(ItemEntity.class, p, r)) j.add(e.getItem().getCount() + "x" + Compat.id(e.getItem().getItem()));
        return j.toString();
    }

    static ItemEntity keepsakeDrop(BlockPos p) {
        for (ItemEntity e : all(ItemEntity.class, p, 4)) if (Keepsake.read(e.getItem()) != null) return e;
        return null;
    }

    static void clearDrops(BlockPos p) { all(ItemEntity.class, p, 30).forEach(Entity::discard); }

    static boolean hurt(LivingEntity e, float amount) {
        //? if >=1.21.2 {
        /*return e.hurtServer(level, level.damageSources().playerAttack(tester), amount);
        *///?} else {
        return e.hurt(level.damageSources().playerAttack(tester), amount);
        //?}
    }

    static boolean hasAdvancement(ServerPlayer p, String name) {
        //? if >=1.21 {
        var a = server.getAdvancements().get(DepartedDelight.id(name));
        //?} else {
        /*var a = server.getAdvancements().getAdvancement(DepartedDelight.id(name));
        *///?}
        if (a == null) throw new RuntimeException("no advancement " + name);
        return p.getAdvancements().getOrStartProgress(a).isDone();
    }

    static String prop(BlockPos p, String name) {
        BlockState s = level.getBlockState(p);
        for (Property<?> q : s.getProperties()) if (q.getName().equals(name)) return s.getValue(q).toString();
        return "none:" + BuiltInRegistries.BLOCK.getKey(s.getBlock());
    }

    static String block(BlockPos p) { return BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).toString(); }

    static List<Item> tagItems(String path) {
        List<Item> l = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(ModTags.item(path)).forEach(h -> l.add(h.value()));
        return l;
    }

    static List<String> ids(List<Item> items) { return items.stream().map(Compat::id).toList(); }

    // ---- tests ----
    static void main() {
        try {
            while ((server = findServer()) == null || !server.isReady()) sleep(50);
            level = server.overworld();
            sleep(500);
            fd = Compat.item("farmersdelight:beef_stew") != null;
            out("farmers delight present: " + fd);
            //? if >=1.20.3
            cmd("tick rate 60");
            rule("doMobSpawning", "spawn_mobs", false);
            rule("doWeatherCycle", "advance_weather", false);
            rule("sendCommandFeedback", "send_command_feedback", false);
            // Everything around the sites keeps ticking, or a guest that strolls away would freeze in place.
            for (int i = 0; i < 31; i++) cmd("forceload add " + (i * 80 - 40) + " -40 " + (i * 80 + 39) + " 55");
            time(24000 + 1000);
            tester = on(() -> join("Tester"));
            run(() -> { tester.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); safe(true); });
            ticks(80);
            check("test player is online", on(() -> level.players().contains(tester) && tester.isAlive()));
            if ("guard".equals(System.getenv("SELFTEST_ONLY"))) { test("guard trace", SelfTest::guardTrace); throw new RuntimeException("trace only, no suite"); }
            test("data", SelfTest::data);
            test("config", SelfTest::config);
            test("tasting", SelfTest::tasting);
            test("tasting rules", SelfTest::tastingRules);
            test("reload", SelfTest::reload);
            test("old and broken keepsakes", SelfTest::oldKeepsakes);
            test("deaths", SelfTest::deaths);
            test("player deaths", SelfTest::playerDeaths);
            test("table", SelfTest::tableTest);
            test("night one", SelfTest::nightOne);
            test("night two", SelfTest::nightTwo);
            test("night five", SelfTest::nightFive);
            test("feast night", SelfTest::feastNight);
        } catch (Throwable t) {
            failed++;
            out("FAIL harness " + t);
            t.printStackTrace(System.out);
        }
        out("RESULT passed=" + passed + " failed=" + failed + " skipped=" + skipped);
        server.halt(false);
    }

    static void data() {
        List<String> recipes = on(() -> {
            List<String> l = new ArrayList<>();
            Compat.recipes(level).forEach(r -> {
                String id = Compat.id(Compat.result(r, level).getItem());
                if (id.startsWith("departeddelight")) l.add(id + " from " + ids(Compat.ingredients(r)));
            });
            return l;
        });
        check("both recipes load", recipes.size() == 2, recipes);
        for (String a : List.of("root", "favorite_dish", "keepsake", "dinner_for_one_more", "full_house", "no_hard_feelings", "recipes/misc/memorial_table", "recipes/misc/recipe_journal")) {
            check("advancement " + a + " loads", on(() -> { hasAdvancement(tester, a); return true; }));
        }
        check("cat find loot table rolls", on(() -> Compat.rollGift(level, tester, "gameplay/cat_find").size() == 1));
        for (FoodType t : FoodType.values()) {
            List<String> l = on(() -> ids(tagItems("dishes/" + t.id())));
            boolean ok = !l.isEmpty() && (!fd || l.stream().anyMatch(s -> s.startsWith("farmersdelight")));
            check("dish tag " + t.id(), ok, l.size());
        }
        for (String f : List.of("guards", "wards", "mounts", "villagers", "companions")) {
            List<Item> l = on(() -> tagItems("favorites/" + f));
            List<String> problems = new ArrayList<>();
            StringJoiner few = new StringJoiner(", ");
            for (Item i : l) {
                FoodType t = on(() -> Dishes.typeOf(level, new ItemStack(i)));
                if (t == null) problems.add(Compat.id(i) + " has no type");
                int clues = on(() -> Dishes.ingredients(level, i).size());
                if (clues == 0) few.add(Compat.id(i));
            }
            check("favorites/" + f + " all have a food type", !l.isEmpty() && problems.isEmpty(), l.size() + " items " + problems + ", without any clue: " + few);
            if (fd) check("favorites/" + f + " contains Farmer's Delight dishes", l.stream().anyMatch(i -> Compat.id(i).startsWith("farmersdelight")));
        }
        check("keepsakes tag", on(() -> tagItems("keepsakes").size() == 5));
        List<String> feasts = on(() -> {
            List<String> l = new ArrayList<>();
            BuiltInRegistries.BLOCK.getTagOrEmpty(ModTags.FEASTS).forEach(h -> l.add(BuiltInRegistries.BLOCK.getKey(h.value()).toString()));
            return l;
        });
        check("feasts tag", feasts.contains("minecraft:cake") && (!fd || feasts.size() > 7), feasts);
        for (TagKey<EntityType<?>> t : List.of(ModTags.GUARDS, ModTags.WARDS, ModTags.MOUNTS)) {
            int[] n = {0};
            run(() -> BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(t).forEach(h -> n[0]++));
            check("entity tag " + t, n[0] > 0, n[0]);
        }
        check("table is mined with an axe", on(() -> new ItemStack(item("iron_axe")).getDestroySpeed(ModBlocks.MEMORIAL_TABLE.defaultBlockState()) > 1));
        if (fd) {
            for (String plate : List.of("shepherds_pie", "stuffed_pumpkin", "honey_glazed_ham", "roast_chicken")) {
                List<String> l = on(() -> ids(Dishes.ingredients(level, item("farmersdelight:" + plate))));
                check("plated " + plate + " has clues", !l.isEmpty(), l);
            }
            check("beef stew clues", on(() -> Dishes.ingredients(level, item("farmersdelight:beef_stew")).size() >= 2), on(() -> ids(Dishes.ingredients(level, item("farmersdelight:beef_stew")))));
        }
        // Every kind of guest picks something valid on its own.
        for (String kind : List.of("wolf", "cat", "horse", "parrot", "villager")) {
            List<String> picks = new ArrayList<>();
            boolean ok = true;
            for (int i = 0; i < 12; i++) {
                GuestNotes n = on(() -> Guests.notesWithFavorite(level, make(kind, "")));
                Item f = Compat.item(n.get(GuestNotes.FAVORITE));
                ok &= f != null && on(() -> Dishes.typeOf(level, new ItemStack(f))) == n.foodType();
                picks.add(n.get(GuestNotes.FAVORITE).replace("farmersdelight:", "").replace("minecraft:", ""));
            }
            check(kind + " picks valid favorites", ok, picks);
        }
    }

    static void config() throws Exception {
        Path dir = com.isensehostility.departeddelight.platform.Platform.configDir();
        Path file = dir.resolve("departeddelight.json");
        String text = Files.readString(file);
        check("config is written on first start", text.contains("\"restNights\": 3") && text.contains("villagersNeedFeeding"), file);
        Files.writeString(file, "{\"restNights\": 5, \"candlesForHonor\": 9999, \"feastNight\": false}");
        ModConfig.load(dir);
        ModConfig c = ModConfig.get();
        check("config is read, clamped and keeps defaults", c.restNights == 5 && c.candlesForHonor == 64 && !c.feastNight && c.guardRadius == 16 && c.hungrySpirits);
        check("config is completed with missing keys", Files.readString(file).contains("guardRadius"));
        Files.writeString(file, "{ broken");
        ModConfig.load(dir);
        check("a broken config is left alone", Files.readString(file).equals("{ broken"));
        Files.writeString(file, text);
        ModConfig.load(dir);
        check("config restored", ModConfig.get().restNights == 3 && ModConfig.get().feastNight);
        ModConfig.get().shortVisitSeconds = 10;
    }

    static List<CompoundTag> journal() {
        for (int i = 0; i < tester.getInventory().getContainerSize(); i++) {
            ItemStack s = tester.getInventory().getItem(i);
            if (s.is(ModItems.RECIPE_JOURNAL)) return Nbt.compounds(StackData.read(s), "Guests");
        }
        return List.of();
    }

    static void tasting() {
        BlockPos p = site(0);
        int[] bowls = {0};
        run(() -> { tp(tester, p.getX() + 0.5, -60, 10.5); tester.getInventory().clearContent(); tester.getInventory().setItem(8, new ItemStack(ModItems.RECIPE_JOURNAL)); });
        String owner = on(() -> nbtUuid(tester));
        LivingEntity wolf = on(() -> spawn("wolf", "Owner:" + owner + ",Tame:1b,CustomName:" + name("Rex"), p));
        run(() -> favorite(wolf, "rabbit_stew"));
        run(() -> { GuestNotes n = GuestNotes.of(wolf); n.remove(GuestNotes.FED); n.save(wolf); });
        messages(tester);
        ItemStack held = on(() -> stack("mushroom_stew", 1));
        run(() -> interact(tester, wolf, held, false));
        check("no tasting without sneaking", on(() -> !GuestNotes.of(wolf).has(GuestNotes.FED) && held.getCount() == 1));
        ItemStack cookies = on(() -> stack("cookie", 3));
        run(() -> interact(tester, wolf, cookies, true));
        check("wrong type rules it out and eats one", on(() -> GuestNotes.of(wolf).isRuledOut(FoodType.SWEETS) && GuestNotes.of(wolf).has(GuestNotes.FED) && cookies.getCount() == 2 && !GuestNotes.of(wolf).has(GuestNotes.TYPE_KNOWN)), messages(tester));
        ItemStack stone = on(() -> stack("stone", 3));
        run(() -> interact(tester, wolf, stone, true));
        check("not food is not a tasting", stone.getCount() == 3 && messages(tester).isEmpty());
        int clues = on(() -> Dishes.ingredients(level, item("rabbit_stew")).size());
        check("rabbit stew has clues", clues >= 3, on(() -> ids(Dishes.ingredients(level, item("rabbit_stew")))));
        for (int i = 1; i <= clues + 1; i++) {
            ItemStack dish = on(() -> stack("mushroom_stew", 1));
            run(() -> { interact(tester, wolf, dish, true); bowls[0] += tester.getInventory().countItem(item("bowl")); clearBowls(); });
            int n = i;
            boolean last = i == clues + 1;
            check("clue " + i, on(() -> dish.isEmpty() && GuestNotes.of(wolf).has(GuestNotes.TYPE_KNOWN)
                    && GuestNotes.of(wolf).count(GuestNotes.CLUES) == Math.min(n, clues) && GuestNotes.of(wolf).has(GuestNotes.FAVORITE_KNOWN) == last), messages(tester));
        }
        check("bowls are returned", bowls[0] == clues + 1, bowls[0]);
        LivingEntity cat = on(() -> spawn("cat", "Owner:" + owner, p.offset(2, 0, 0)));
        run(() -> favorite(cat, "cooked_cod"));
        ItemStack cod = on(() -> stack("cooked_cod", 2));
        run(() -> interact(tester, cat, cod, true));
        check("favorite dish is recognised", on(() -> GuestNotes.of(cat).has(GuestNotes.FAVORITE_KNOWN) && cod.getCount() == 1), messages(tester));
        check("favorite dish advancement", on(() -> hasAdvancement(tester, "favorite_dish")));
        check("journal has one page per guest, newest first", on(() -> {
            List<CompoundTag> j = journal();
            return j.size() == 2 && GuestNotes.of(j.get(0)).get(GuestNotes.GUEST).equals(cat.getStringUUID()) && Nbt.string(j.get(1), "Name").equals("Rex")
                    && Nbt.strings(j.get(1), "Clues").size() == clues;
        }), on(() -> journal().toString()));
        LivingEntity wild = on(() -> spawn("wolf", "", p.offset(-2, 0, 0)));
        ItemStack again = on(() -> stack("cookie", 1));
        run(() -> interact(tester, wild, again, true));
        check("wild animals are not guests", again.getCount() == 1);
        LivingEntity villager = on(() -> spawn("villager", "", p.offset(0, 0, -3)));
        ItemStack bread = on(() -> stack("bread", 1));
        run(() -> interact(tester, villager, bread, true));
        check("villagers can be fed", on(() -> GuestNotes.of(villager).has(GuestNotes.FED) && bread.isEmpty()));
        // A favorite from the real tags, end to end.
        LivingEntity horse = on(() -> spawn("horse", "Tame:1b,Owner:" + owner, p.offset(0, 0, 3)));
        run(() -> interact(tester, horse, stack("cookie", 1), true));
        Item fav = on(() -> Compat.item(GuestNotes.of(horse).get(GuestNotes.FAVORITE)));
        run(() -> interact(tester, horse, new ItemStack(fav), true));
        check("a naturally chosen favorite works", on(() -> GuestNotes.of(horse).has(GuestNotes.FAVORITE_KNOWN)), Compat.id(fav));
        run(() -> { for (LivingEntity e : List.of(wolf, cat, wild, villager, horse)) e.discard(); tester.getInventory().clearContent(); clearDrops(p); });
    }

    static String name(String n) {
        //? if >=1.21.5 {
        /*return "\"" + n + "\"";
        *///?} else {
        return "'{\"text\":\"" + n + "\"}'";
        //?}
    }

    static String nbtUuid(Entity e) {
        int[] a = {(int) (e.getUUID().getMostSignificantBits() >> 32), (int) e.getUUID().getMostSignificantBits(), (int) (e.getUUID().getLeastSignificantBits() >> 32), (int) e.getUUID().getLeastSignificantBits()};
        return "[I;" + a[0] + "," + a[1] + "," + a[2] + "," + a[3] + "]";
    }

    static void death(String label, String id, String data, boolean fed, Item expected) {
        BlockPos p = site(1);
        LivingEntity e = on(() -> spawn(id, data, p));
        if (fed) run(() -> interact(tester, e, stack("cookie", 1), true));
        ticks(3);
        run(() -> { clearDrops(p); hurt(e, 10000); });
        boolean died = until(20, () -> !e.isAlive());
        ItemEntity drop = on(() -> keepsakeDrop(p));
        if (expected == null) {
            check(label + " leaves nothing", died && drop == null, on(() -> dropsText(p, 4)));
        } else {
            check(label + " leaves " + Compat.id(expected), died && drop != null && drop.getItem().is(expected), drop == null ? dropsText(p, 4) : describe(drop.getItem().getHoverName()));
            if (drop != null && fed) check(label + " keepsake keeps the notes", on(() -> Keepsake.read(drop.getItem()).notes().isRuledOut(FoodType.SWEETS) || Keepsake.read(drop.getItem()).notes().has(GuestNotes.TYPE_KNOWN)));
        }
        run(() -> clearDrops(p));
    }

    static void deaths() {
        run(() -> tp(tester, site(1).getX() + 0.5, -60, 12.5));
        String o = "Owner:" + STRANGER;
        death("tamed wolf", "wolf", o + ",CustomName:" + name("Rex"), true, ModItems.COLLAR);
        death("tamed cat", "cat", o, false, ModItems.CAT_BELL);
        death("tamed horse", "horse", "Tame:1b," + o, false, ModItems.SADDLE_TAG);
        death("tamed parrot", "parrot", o, false, ModItems.COLLAR);
        death("tamed donkey", "donkey", "Tame:1b," + o, false, ModItems.SADDLE_TAG);
        death("wild wolf", "wolf", "", false, null);
        death("wild horse", "horse", "", false, null);
        death("unfed villager", "villager", "", false, null);
        death("fed villager", "villager", "", true, ModItems.APRON);
        death("wild camel", "camel", "", false, null);
        death("named camel", "camel", "CustomName:" + name("Sandy"), false, ModItems.SADDLE_TAG);
        death("fed camel", "camel", "", true, ModItems.SADDLE_TAG);
        death("zombie", "zombie", "", false, null);
        LivingEntity e = on(() -> spawn("wolf", o, site(1)));
        run(() -> hurt(e, 10000));
        ticks(2);
        ItemEntity drop = on(() -> keepsakeDrop(site(1)));
        check("keepsake never despawns or burns", on(() -> drop != null && Nbt.integer(Compat.save(drop), "Age") == -32768 && drop.fireImmune()), drop == null ? null : on(() -> Nbt.integer(Compat.save(drop), "Age")));
        check("unnamed keepsake uses a translatable name", on(() -> describe(drop.getItem().getHoverName()).contains("entity.minecraft.wolf")), on(() -> describe(drop.getItem().getHoverName())));
        run(() -> clearDrops(site(1)));
        run(() -> { ModConfig.get().villagersNeedFeeding = false; });
        death("unfed villager with feeding off", "villager", "", false, ModItems.APRON);
        run(() -> { ModConfig.get().villagersNeedFeeding = true; });
        check("empty keepsake is ignored", on(() -> Keepsake.read(new ItemStack(ModItems.COLLAR)) == null));
    }

    static ItemStack locket(String name, int levels) {
        ServerPlayer p = on(() -> join(name));
        BlockPos pos = site(1);
        run(() -> { tp(p, pos.getX() + 0.5, -60, 8.5); p.giveExperienceLevels(levels); p.awardStat(Stats.ITEM_USED.get(item("rabbit_stew")), 5); p.awardStat(Stats.ITEM_USED.get(item("bread")), 2); });
        ticks(3);
        run(() -> clearDrops(pos));
        cmd("kill " + name);
        ticks(3);
        ItemStack found = on(() -> { ItemEntity d = keepsakeDrop(pos); return d == null ? (p.getInventory().countItem(ModItems.LOCKET) > 0 ? new ItemStack(item("stone")) : ItemStack.EMPTY) : d.getItem().copy(); });
        run(() -> { server.getPlayerList().remove(p); clearDrops(pos); all(ExperienceOrb.class, pos, 20).forEach(Entity::discard); });
        return found;
    }

    static ItemStack locketA, locketB, locketC;

    static void playerDeaths() {
        locketA = locket("Ghosty", 30);
        check("player death leaves a locket", locketA.is(ModItems.LOCKET), describe(locketA.getHoverName()));
        check("locket remembers the lost experience", on(() -> Keepsake.read(locketA).lostExperience() == 1295), on(() -> Keepsake.read(locketA).lostExperience()));
        check("locket knows the most eaten food", on(() -> Keepsake.read(locketA).notes().get(GuestNotes.FAVORITE).equals("minecraft:rabbit_stew") && Keepsake.read(locketA).notes().has(GuestNotes.FAVORITE_KNOWN)));
        check("no locket below the threshold", locket("Newbie", 2).isEmpty());
        rule("keepInventory", "keep_inventory", true);
        check("no locket with keepInventory", locket("Keeper", 30).isEmpty());
        rule("keepInventory", "keep_inventory", false);
        locketB = locket("Ghosty2", 30);
        locketC = locket("Ghosty3", 10);
        check("two more lockets", locketB.is(ModItems.LOCKET) && locketC.is(ModItems.LOCKET));
    }

    static void tableTest() {
        BlockPos g = site(2).below();
        BlockPos p = site(2);
        run(() -> { tp(tester, p.getX() + 0.5, -60, 12.5); tester.getInventory().clearContent(); });
        run(() -> use(tester, g, new ItemStack(ModItems.MEMORIAL_TABLE)));
        check("table can be placed", on(() -> block(p).equals("departeddelight:memorial_table")), on(() -> block(p) + " facing " + prop(p, "facing")));
        ItemStack k = on(() -> keepsake("wolf", "Owner:" + STRANGER + ",CustomName:" + name("Rex"), "rabbit_stew"));
        messages(tester);
        ItemStack inHand = k.copy();
        run(() -> use(tester, p, inHand));
        check("keepsake is placed", on(() -> inHand.isEmpty() && Keepsake.read(table(p).keepsake()) != null), messages(tester));
        ItemStack second = k.copy();
        run(() -> use(tester, p, second));
        check("second keepsake is refused", second.getCount() == 1);
        ItemStack stone = on(() -> stack("diamond", 1));
        run(() -> use(tester, p, stone));
        check("only food can be served", on(() -> stone.getCount() == 1 && table(p).dish().isEmpty()));
        ItemStack stew = on(() -> stack("rabbit_stew", 1));
        run(() -> use(tester, p, stew));
        check("dish is placed", on(() -> stew.isEmpty() && table(p).dish().is(item("rabbit_stew"))), messages(tester));
        BlockPos copy = p.offset(4, 0, 0);
        cmd("clone " + xyz(p) + " " + xyz(p) + " " + xyz(copy));
        check("contents survive saving and loading", on(() -> table(copy).dish().is(item("rabbit_stew")) && Keepsake.read(table(copy).keepsake()).name().getString().equals("Rex") && Keepsake.read(table(copy).keepsake()).notes().get(GuestNotes.FAVORITE).equals("minecraft:rabbit_stew")));
        ticks(150);
        check("nothing happens by day", on(() -> !table(p).dish().isEmpty() && ghost(2) == null));
        run(() -> { clearDrops(p); tester.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); tester.gameMode.destroyBlock(copy); });
        ticks(2);
        check("breaking drops table, keepsake and dish", on(() -> drops(copy, 3, "departeddelight:memorial_table") == 1 && drops(copy, 3, "rabbit_stew") == 1 && drops(copy, 3, "departeddelight:collar") == 1), on(() -> dropsText(copy, 3)));
        run(() -> { clearDrops(p); use(tester, p, ItemStack.EMPTY); });
        check("empty hand takes the dish first", on(() -> table(p).dish().isEmpty() && !table(p).keepsake().isEmpty() && tester.getInventory().countItem(item("rabbit_stew")) == 1));
        run(() -> { tester.getInventory().clearContent(); use(tester, p, ItemStack.EMPTY); });
        check("then the keepsake", on(() -> table(p).keepsake().isEmpty() && tester.getInventory().countItem(ModItems.COLLAR) == 1));
        run(() -> { tester.getInventory().clearContent(); use(tester, p, ItemStack.EMPTY); });
        check("an empty table gives nothing", on(() -> tester.getInventory().isEmpty()));
        // not in the nether
        ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
        check("dimensions without nights are recognised", on(() -> !Times.hasNights(nether) && Times.hasNights(level) && !Times.isNight(level)));
        run(() -> { tester.getInventory().clearContent(); clearDrops(p); });
    }

    static String offers() {
        //? if >=1.21 {
        String c = "count:", one = "";
        //?} else {
        /*String c = "Count:", one = "b";
        *///?}
        return "Offers:{Recipes:[{buy:{id:\"minecraft:emerald\"," + c + "10" + one + "},sell:{id:\"minecraft:book\"," + c + "1" + one + "},uses:12,maxUses:12,rewardExp:1b,xp:1,priceMultiplier:0.05f,specialPrice:0,demand:0},"
                + "{buy:{id:\"minecraft:emerald\"," + c + "4" + one + "},sell:{id:\"minecraft:clock\"," + c + "1" + one + "},uses:0,maxUses:12,rewardExp:1b,xp:1,priceMultiplier:0.05f,specialPrice:0,demand:0}]}";
    }

    static void click(MerchantMenu m, int slot, boolean shift) {
        //? if >=26.1 {
        /*m.clicked(slot, 0, shift ? net.minecraft.world.inventory.ContainerInput.QUICK_MOVE : net.minecraft.world.inventory.ContainerInput.PICKUP, tester);
        *///?} else {
        m.clicked(slot, 0, shift ? net.minecraft.world.inventory.ClickType.QUICK_MOVE : net.minecraft.world.inventory.ClickType.PICKUP, tester);
        //?}
    }

    static boolean saddled(LivingEntity e) { return ((AbstractHorse) e).isSaddled(); }

    static void shop(int site, boolean honored, boolean shift) {
        String l = honored ? "honored shop" : "plain shop";
        LivingEntity g = on(() -> ghost(site));
        check(l + ": ghost villager came", g instanceof AbstractVillager && on(() -> Ghosts.isHonored(g)) == honored);
        run(() -> { tp(tester, g.getX(), g.getY(), g.getZ() + 2); tester.getInventory().clearContent(); });
        check(l + ": offers are back in stock", on(() -> ((AbstractVillager) g).getOffers().stream().noneMatch(o -> o.isOutOfStock())), on(() -> ((AbstractVillager) g).getOffers().size()));
        run(() -> { interact(tester, g, ItemStack.EMPTY, false); tester.doCloseContainer(); });
        run(() -> interact(tester, g, ItemStack.EMPTY, false));
        check(l + ": opens", on(() -> tester.containerMenu instanceof MerchantMenu));
        MerchantMenu m = (MerchantMenu) tester.containerMenu;
        int price = on(() -> ((AbstractVillager) g).getOffers().get(0).getCostA().getCount());
        check(l + ": price", price == (honored ? 5 : 10), price);
        run(() -> { tester.getInventory().add(stack("emerald", 64)); m.setSelectionHint(0); m.tryMoveItems(0); });
        ticks(30);
        check(l + ": price holds while the shop is open", on(() -> ((AbstractVillager) g).getOffers().get(0).getCostA().getCount()) == price);
        check(l + ": result is offered", on(() -> m.getSlot(2).getItem().is(item("book"))), on(() -> m.getSlot(2).getItem()));
        check(l + ": screen shows open offers first", on(() -> { messages(tester); return lastOffers != null && lastOffers.stream().noneMatch(o -> o.isOutOfStock()); }));
        run(() -> click(m, 2, shift));
        check(l + ": open screen crosses out every offer", on(() -> { messages(tester); return lastOffers.stream().allMatch(o -> o.isOutOfStock()); }));
        run(() -> { if (!shift) { click(m, 2, false); click(m, 2, false); } });
        run(() -> { m.setSelectionHint(1); m.tryMoveItems(1); click(m, 2, shift); });
        run(() -> tester.doCloseContainer());
        ticks(2);
        check(l + ": exactly one trade", on(() -> tester.getInventory().countItem(item("book")) == 1 && tester.getInventory().countItem(item("clock")) == 0
                && tester.getInventory().countItem(item("emerald")) == 64 - price), on(() -> tester.getInventory().countItem(item("book")) + " books, " + tester.getInventory().countItem(item("emerald")) + " emeralds"));
        ticks(30);
        check(l + ": stays closed", on(() -> ((AbstractVillager) g).getOffers().stream().allMatch(o -> o.isOutOfStock())));
        run(() -> tester.getInventory().clearContent());
    }

    static void nightOne() {
        // --- set everything up by day ---
        for (int i = 3; i <= 17; i++) build(i);
        for (int i : new int[]{4, 5, 7, 11, 14}) candles(i);
        String o = "Owner:" + STRANGER;
        serve(3, on(() -> keepsake("wolf", o + ",Sitting:1b,Health:3f,CustomName:" + name("Rex"), "rabbit_stew")), "rabbit_stew");
        serve(4, on(() -> keepsake("cat", o, "rabbit_stew")), "rabbit_stew");
        // A horse that died with saddle and armor on.
        LivingEntity horse = on(() -> spawn("horse", "Tame:1b," + o, site(5).offset(0, 0, 6)));
        //? if >=1.21 {
        String armorSlot = "armor.body";
        //?} else {
        /*String armorSlot = "horse.armor";
        *///?}
        //? if >=1.21.5 {
        /*String saddleSlot = "saddle";
        *///?} else {
        String saddleSlot = "horse.saddle";
        //?}
        //? if >=1.21 {
        run(() -> horse.setItemSlot(EquipmentSlot.BODY, stack("iron_horse_armor", 1)));
        run(() -> ((Mob) horse).setGuaranteedDrop(EquipmentSlot.BODY));
        //?} else
        /*cmd("item replace entity " + horse.getStringUUID() + " " + armorSlot + " with minecraft:iron_horse_armor");*/
        cmd("item replace entity " + horse.getStringUUID() + " " + saddleSlot + " with minecraft:saddle");
        //? if >=1.21.5
        /*run(() -> ((Mob) horse).setGuaranteedDrop(EquipmentSlot.SADDLE));*/
        check("test horse wears saddle and armor", on(() -> saddled(horse) && Compat.save(horse).toString().contains("iron_horse_armor")));
        run(() -> { favorite(horse, "rabbit_stew"); hurt(horse, 10000); });
        ticks(3);
        ItemStack tag = on(() -> { ItemEntity d = keepsakeDrop(horse.blockPosition()); return d.getItem().copy(); });
        check("horse gear drops once, normally", on(() -> drops(site(5), 12, "saddle") == 1 && drops(site(5), 12, "iron_horse_armor") == 1), on(() -> dropsText(site(5), 12)));
        check("keepsake holds no gear", on(() -> !Keepsake.read(tag).entity().toString().contains("iron_horse_armor") && !Keepsake.read(tag).entity().toString().contains("minecraft:saddle")));
        run(() -> clearDrops(site(5)));
        serve(5, tag, "rabbit_stew");
        // The farmer, with a row of ripe wheat and onions.
        cmd("fill " + xyz(site(6).offset(2, -1, 2)) + " " + xyz(site(6).offset(5, -1, 2)) + " minecraft:farmland[moisture=7]");
        cmd("fill " + xyz(site(6).offset(2, 0, 2)) + " " + xyz(site(6).offset(4, 0, 2)) + " minecraft:wheat[age=7]");
        if (fd) cmd("setblock " + xyz(site(6).offset(5, 0, 2)) + " farmersdelight:onions[age=7]");
        serve(6, on(() -> keepsake("villager", "VillagerData:{profession:\"minecraft:farmer\",level:2,type:\"minecraft:plains\"}", "rabbit_stew")), "rabbit_stew");
        String librarian = "VillagerData:{profession:\"minecraft:librarian\",level:2,type:\"minecraft:plains\"}," + offers();
        serve(7, on(() -> keepsake("villager", librarian, "rabbit_stew")), "rabbit_stew");
        serve(8, on(() -> keepsake("villager", librarian, "rabbit_stew")), "rabbit_stew");
        // Two wrong dishes next to a chest.
        for (int i : new int[]{9, 10}) {
            cmd("setblock " + xyz(site(i).offset(3, 0, 0)) + " minecraft:chest");
            run(() -> ((Container) level.getBlockEntity(site(i).offset(3, 0, 0))).setItem(4, stack("bread", 10)));
            serve(i, on(() -> keepsake("wolf", o, "rabbit_stew")), "cookie");
        }
        serve(11, on(() -> keepsake("parrot", o, "rabbit_stew")), "rabbit_stew");
        serve(12, on(() -> keepsake("wolf", o, "rabbit_stew")), "mushroom_stew");
        serve(13, locketA, "rabbit_stew");
        serve(14, locketB, "rabbit_stew");
        serve(15, locketC, "rabbit_stew");
        // A donkey that died with a full chest.
        serve(16, on(() -> keepsake("donkey", "Tame:1b," + o + ",ChestedHorse:1b,Items:[{Slot:2b,id:\"minecraft:diamond\",Count:3b,count:3}]", "rabbit_stew")), "rabbit_stew");
        // Spirits are not allowed to steal here.
        cmd("setblock " + xyz(site(17).offset(3, 0, 0)) + " minecraft:chest");
        run(() -> ((Container) level.getBlockEntity(site(17).offset(3, 0, 0))).setItem(4, stack("bread", 10)));
        ServerPlayer ghosty = on(() -> join("Ghosty"));
        ServerPlayer ghosty2 = on(() -> join("Ghosty2", "Renamed"));
        run(() -> { tp(ghosty, site(13).getX() + 4, -60, 12); tp(ghosty2, site(14).getX() + 4, -60, 12); ghosty.setExperiencePoints(0); ghosty2.setExperiencePoints(0); });
        check("players start without experience", on(() -> ghosty.totalExperience == 0 && ghosty2.totalExperience == 0));
        run(() -> tp(tester, site(3).getX() + 0.5, -60, 14));
        messages(tester);

        // --- night falls through the normal clock ---
        time(24000 + 12540);
        check("still day", on(() -> !Times.isNight(level)));
        check("day number", on(() -> Times.today(level) == 1));
        check("the guest arrives after nightfall", until(400, () -> ghost(3) != null), messages(tester));
        check("all guests arrive", until(200, () -> { for (int i : new int[]{3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 16}) if (ghost(i) == null) return false; return true; }),
                on(() -> { List<Integer> missing = new ArrayList<>(); for (int i : new int[]{3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 16}) if (ghost(i) == null) missing.add(i); return "missing " + missing; }));
        LivingEntity visitor = on(() -> ghost(12));
        long visitStart = on(() -> level.getGameTime());

        // player ghosts
        check("player ghost returns half the experience", on(() -> ghosty.totalExperience) == 648, on(() -> ghosty.totalExperience));
        check("honored player ghost returns 80 percent", on(() -> ghosty2.totalExperience) == 1036, on(() -> ghosty2.totalExperience));
        check("locket is used up", on(() -> table(13).keepsake().isEmpty() && table(13).dish().isEmpty() && table(14).keepsake().isEmpty()));
        check("player ghost carries the name", on(() -> ghost(13) instanceof DepartedPlayer d && d.getCustomName().getString().equals("Ghosty")));
        int orbs = on(() -> { int n = 0; for (ExperienceOrb e : all(ExperienceOrb.class, site(15), 12)) { CompoundTag t = Compat.save(e); n += Nbt.integer(t, "Value") * Nbt.integer(t, "Count"); } return n; });
        check("without the player nearby it comes as orbs", orbs > 0, orbs);

        // guard
        LivingEntity wolf = on(() -> ghost(3));
        check("wolf: is a ghost, not honored, standing, full health", on(() -> Ghosts.isGhost(wolf) && !Ghosts.isHonored(wolf) && !((TamableAnimal) wolf).isOrderedToSit() && !((TamableAnimal) wolf).isInSittingPose() && wolf.getHealth() == wolf.getMaxHealth()), on(() -> wolf.getHealth() + "/" + wolf.getMaxHealth()));
        check("keepsake rests three nights", on(() -> Keepsake.read(table(3).keepsake()).nightsToRest(level)) == 3);
        check("dish is eaten, bowl is left", on(() -> table(3).dish().isEmpty() && drops(site(3), 4, "bowl") == 1), on(() -> dropsText(site(3), 4)));
        check("favorite is now known on the keepsake", on(() -> Keepsake.read(table(3).keepsake()).notes().has(GuestNotes.FAVORITE_KNOWN)));
        check("dinner advancement", on(() -> hasAdvancement(tester, "dinner_for_one_more")), messages(tester));
        LivingEntity zombie = on(() -> spawn("zombie", "PersistenceRequired:1b", site(3).offset(8, 0, 2)));
        check("wolf attacks a zombie near the table", until(400, () -> !zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth() - 0.5f), on(() -> zombie.getHealth()));
        float before = on(() -> wolf.getHealth());
        check("ghosts cannot be hurt", on(() -> !hurt(wolf, 50)) && on(() -> wolf.getHealth()) == before);
        messages(tester);
        run(() -> { tp(tester, wolf.getX(), wolf.getY(), wolf.getZ() + 1); interact(tester, wolf, ItemStack.EMPTY, false); });
        check("touching a ghost does nothing but a message", on(() -> !((TamableAnimal) wolf).isOrderedToSit()), messages(tester));
        check("ghost mark survives saving", on(() -> { CompoundTag t = Compat.save(wolf); t.putString("id", "minecraft:wolf"); return Ghosts.isGhost((LivingEntity) Compat.load(t, level)) && GuestNotes.of((LivingEntity) Compat.load(t, level)).has(GuestNotes.GIFT); }));
        ItemStack carrot = on(() -> stack("rabbit_stew", 1));
        run(() -> interact(tester, wolf, carrot, true));
        check("ghosts do not taste", carrot.getCount() == 1);

        // ward
        LivingEntity cat = on(() -> ghost(4));
        check("cat: honored", on(() -> Ghosts.isHonored(cat)));
        check("honored cat brings a find", on(() -> all(ItemEntity.class, site(4), 8).size()) >= 2, on(() -> dropsText(site(4), 8)));
        Creeper creeper = (Creeper) on(() -> spawn("creeper", "PersistenceRequired:1b", cat.blockPosition().offset(3, 0, 0)));
        ServerPlayer bait = ghosty;
        run(() -> { tp(bait, creeper.getX() + 2, -60, creeper.getZ()); creeper.setTarget(bait); });
        boolean fled = until(300, () -> creeper.isAlive() && creeper.distanceToSqr(cat) > 64);
        check("cat drives a creeper away", fled, on(() -> "alive " + creeper.isAlive() + ", distance " + Math.sqrt(creeper.distanceToSqr(cat))));
        run(creeper::discard);

        // mount
        LivingEntity steed = on(() -> ghost(5));
        check("horse: saddled, honored, without old armor", on(() -> saddled(steed) && Ghosts.isHonored(steed) && !Compat.save(steed).toString().contains("iron_horse_armor")));
        run(() -> { tp(tester, steed.getX(), steed.getY(), steed.getZ() + 1); interact(tester, steed, ItemStack.EMPTY, false); });
        check("horse can be ridden", on(() -> tester.getVehicle() == steed), messages(tester));
        check("rider is in control", on(() -> steed.getControllingPassenger() == tester));
        check("honored horse is faster", on(() -> steed.getAttributeValue(Attributes.MOVEMENT_SPEED) > steed.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 1.3));
        run(() -> tester.stopRiding());
        cmd("fill " + xyz(site(5).offset(-8, -3, -8)) + " " + xyz(site(5).offset(-4, -1, -4)) + " minecraft:water");
        run(() -> Compat.moveTo(steed, site(5).getX() - 5.5, -59.5, 2.5, 0));
        ticks(40);
        check("honored horse stands on water like a strider", on(() -> steed.getY() >= -60.51 && !steed.isUnderWater()), on(() -> steed.getY()));
        boolean[] sank = {false};
        for (int i = 0; i < 30; i++) {
            run(() -> { steed.move(MoverType.SELF, new Vec3(0.1, -0.08, 0)); sank[0] |= steed.getY() < -60.51; });
            ticks(1);
        }
        check("and crosses it without sinking", !sank[0], on(() -> steed.position()));
        LivingEntity mule = on(() -> ghost(16));
        check("donkey: saddled, chest and contents stay behind", on(() -> saddled(mule) && !Compat.save(mule).toString().contains("diamond")), on(() -> dropsText(site(16), 8)));
        run(() -> interact(tester, mule, ItemStack.EMPTY, true));
        check("sneaking does not open or mount a ghost", on(() -> tester.getVehicle() == null && tester.containerMenu == tester.inventoryMenu));

        // farm
        LivingEntity farmer = on(() -> ghost(6));
        check("farmer harvests and replants", until(1200, () -> { for (int x = 2; x <= (fd ? 5 : 4); x++) if (!(level.getBlockState(site(6).offset(x, 0, 2)).getBlock() instanceof CropBlock) || prop(site(6).offset(x, 0, 2), "age").equals("7")) return false; return true; }),
                on(() -> { StringJoiner j = new StringJoiner(", "); for (int x = 2; x <= 5; x++) j.add(block(site(6).offset(x, 0, 2)) + "=" + prop(site(6).offset(x, 0, 2), "age")); return j + " drops " + dropsText(site(6), 10) + " farmer " + state(farmer); }));
        check("the harvest is left on the ground", on(() -> drops(site(6), 10, "wheat") >= 3));
        check("farmer also trades", on(() -> { interact(tester, ghost(6), ItemStack.EMPTY, false); boolean open = tester.containerMenu instanceof MerchantMenu; tester.doCloseContainer(); return open; }));

        // trade
        shop(7, true, false);
        shop(8, false, true);

        // company
        LivingEntity parrot = on(() -> ghost(11));
        run(() -> tp(tester, parrot.getX(), parrot.getY(), parrot.getZ() + 2));
        ticks(40);
        check("parrot gives comfort", on(() -> tester.getActiveEffects().size() >= 2), on(() -> tester.getActiveEffects().toString()));

        // hungry spirits
        for (int i : new int[]{9, 10}) check("spirit " + i + " appears instead of a guest", on(() -> ghost(i) == null && all(HungrySpirit.class, site(i), 16).size() == 1 && Keepsake.read(table(i).keepsake()).nightsToRest(level) == 1));
        HungrySpirit thief = on(() -> all(HungrySpirit.class, site(9), 16).get(0));
        HungrySpirit guest = on(() -> all(HungrySpirit.class, site(10), 16).get(0));
        check("spirits steal four pieces of food", until(800, () -> thief.getMainHandItem().getCount() == 4 && guest.getMainHandItem().getCount() == 4), on(() -> thief.getMainHandItem() + " " + guest.getMainHandItem()));
        check("the rest stays in the chest", on(() -> ((Container) level.getBlockEntity(site(9).offset(3, 0, 0))).getItem(4).getCount()) == 6);
        run(() -> { tp(tester, thief.getX(), thief.getY(), thief.getZ() + 1.5); tester.setHealth(20); safe(false); });
        ticks(100);
        check("spirits never attack", on(() -> thief.getTarget() == null && tester.getHealth() == 20));
        run(() -> { clearDrops(site(9)); hurt(thief, 2); });
        ticks(40);
        check("not even when hit", on(() -> thief.isAlive() && thief.getTarget() == null && tester.getHealth() == 20), on(() -> thief.getHealth()));
        run(() -> { hurt(thief, 1000); safe(true); });
        ticks(3);
        check("a defeated spirit drops the food", on(() -> drops(site(9), 20, "bread")) == 4, on(() -> dropsText(site(9), 20)));
        run(() -> { clearDrops(site(10)); messages(tester); });
        ItemStack gift = on(() -> stack("mushroom_stew", 1));
        run(() -> { tp(tester, guest.getX(), guest.getY(), guest.getZ() + 1); tester.getInventory().clearContent(); interact(tester, guest, gift, false); });
        check("a fed spirit returns the food and leaves", on(() -> !guest.isAlive() && drops(site(10), 20, "bread") == 4 && gift.isEmpty() && tester.getInventory().countItem(item("bowl")) == 1), messages(tester));
        check("no hard feelings advancement", on(() -> hasAdvancement(tester, "no_hard_feelings")));
        rule("mobGriefing", "mob_griefing", false);
        run(() -> HungrySpirit.summon(level, site(17)));
        ticks(250);
        Supplier<Integer> chest = () -> on(() -> ((Container) level.getBlockEntity(site(17).offset(3, 0, 0))).getItem(4).getCount());
        check("no stealing without mobGriefing", chest.get() == 10);
        run(() -> { ModConfig.get().spiritsStealFood = false; });
        rule("mobGriefing", "mob_griefing", true);
        ticks(250);
        check("no stealing when turned off", chest.get() == 10);
        cmd("difficulty peaceful");
        ticks(10);
        check("peaceful keeps the spirit", on(() -> all(HungrySpirit.class, site(17), 30).size()) == 1);
        cmd("difficulty normal");

        // short visit
        check("short visit brings no gift and adds a clue", on(() -> { GuestNotes n = Keepsake.read(table(12).keepsake()).notes(); return n.count(GuestNotes.CLUES) == 1 && n.has(GuestNotes.TYPE_KNOWN) && !n.has(GuestNotes.FAVORITE_KNOWN) && Keepsake.read(table(12).keepsake()).nightsToRest(level) == 1; }));
        check("short visitor left after its time", until(400, () -> !visitor.isAlive() || visitor.isRemoved()), on(() -> level.getGameTime() - visitStart));
        check("ghosts with a gift are still here", on(() -> !wolf.isRemoved() && !farmer.isRemoved() && ghost(7) != null && ghost(13) != null), on(() -> "wolf " + state(wolf) + "; villager " + state(ghost(7)) + "; player " + state(ghost(13))));

        // kill
        run(() -> { clearDrops(site(4)); clearDrops(steed.blockPosition()); });
        cmd("kill " + cat.getStringUUID());
        cmd("kill " + steed.getStringUUID());
        ticks(30);
        check("a killed ghost leaves nothing", on(() -> !cat.isAlive() && !steed.isAlive() && dropsText(site(4), 20).isEmpty() && dropsText(site(5), 20).isEmpty()), on(() -> dropsText(site(4), 20) + dropsText(site(5), 20)));

        // dawn
        LivingEntity ride = mule;
        run(() -> { tp(tester, ride.getX(), ride.getY(), ride.getZ() + 1); interact(tester, ride, ItemStack.EMPTY, false); });
        check("riding until dawn", on(() -> tester.getVehicle() == ride));
        run(() -> clearDrops(site(16)));
        time(24000 + 23380);
        check("still night", on(() -> Times.isNight(level) && ride.isAlive()));
        ticks(80);
        check("everyone leaves at dawn", on(() -> { for (int i = 3; i <= 16; i++) if (ghost(i) != null) return false; return !ride.isAlive() && tester.getVehicle() == null; }),
                messages(tester) + on(() -> { StringJoiner j = new StringJoiner(", "); for (int i = 3; i <= 16; i++) if (ghost(i) != null) j.add(i + " " + ghost(i).position() + " age " + ghost(i).tickCount); return " left: " + j; }));
        check("spirits leave at dawn", on(() -> all(HungrySpirit.class, site(17), 40).isEmpty()));
        check("nothing is left behind at dawn", on(() -> dropsText(site(16), 20).isEmpty()), on(() -> dropsText(site(16), 20)));
        run(() -> { server.getPlayerList().remove(ghosty); server.getPlayerList().remove(ghosty2); ModConfig.get().spiritsStealFood = true; });
    }

    static void nightTwo() {
        serve(3, ItemStack.EMPTY, "rabbit_stew");   // rests two more nights
        serve(9, ItemStack.EMPTY, "rabbit_stew");   // rested one night
        // A cake on an ordinary night is not a feast.
        cmd("setblock " + xyz(site(18).offset(2, 0, 0)) + " minecraft:cake");
        build(18);
        serve(18, on(() -> keepsake("wolf", "Owner:" + STRANGER, "rabbit_stew")), null);
        // The owner is around this time.
        build(19);
        serve(19, on(() -> keepsake("wolf", "Owner:" + nbtUuid(tester), "rabbit_stew")), "rabbit_stew");
        run(() -> tp(tester, site(19).getX() + 10.5, -60, 8.5));
        time(48000 + 12590);
        check("one rest night is enough after a wrong dish", until(300, () -> ghost(9) != null));
        check("pet with its owner near", until(300, () -> ghost(19) != null));
        LivingEntity follower = on(() -> ghost(19));
        run(() -> Compat.moveTo(follower, site(19).getX() - 0.31, -60, 8.5, 270));
        check("pets walk around the table to their owner", until(300, () -> follower.distanceToSqr(tester) < 36), on(() -> state(follower)));
        LivingEntity zombie = on(() -> spawn("zombie", "PersistenceRequired:1b", site(19).offset(20, 0, 0)));
        check("wolf protects its owner", until(500, () -> !zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth() - 0.5f), on(() -> "owner alive " + tester.isAlive() + ", wolf " + (ghost(19) == null ? "gone" : ghost(19).position() + " target " + ((Mob) ghost(19)).getTarget()) + ", zombie " + zombie.position() + " " + zombie.isAlive()));
        check("a resting guest does not come", on(() -> ghost(3) == null && !table(3).dish().isEmpty() && Keepsake.read(table(3).keepsake()).nightsToRest(level) == 2), on(() -> Keepsake.read(table(3).keepsake()).nightsToRest(level)));
        check("no feast without a full moon", on(() -> ghost(18) == null && prop(site(18).offset(2, 0, 0), "bites").equals("0")));
        // Back to day zero, as if an admin had turned the clock back.
        run(() -> zombie.discard());
        time(12700);
        check("turning the clock back does not trap a guest", until(300, () -> ghost(3) != null), on(() -> Keepsake.read(table(3).keepsake()).nightsToRest(level)));
        time(23500);
        ticks(60);
        // Four nights after visit one.
        time(4 * 24000 + 1000);
        check("dawn cleared everyone", on(() -> ghost(3) == null && ghost(9) == null && ghost(19) == null));
    }

    static void tastingRules() {
        BlockPos p = site(0);
        run(() -> { tp(tester, p.getX() + 0.5, -60, 10.5); tester.getInventory().clearContent(); });
        LivingEntity wolf = on(() -> spawn("wolf", "Owner:" + STRANGER, p));
        ItemStack cookies = on(() -> stack("cookie", 5));
        run(() -> interact(tester, wolf, cookies, true));
        check("first tasting uses one", cookies.getCount() == 4);
        run(() -> { for (int i = 0; i < 5; i++) { interactNow(tester, wolf, cookies, true); tester.getCooldowns().tick(); } });
        check("holding the button uses nothing more up", cookies.getCount() == 4, cookies.getCount());
        run(() -> interact(tester, wolf, cookies, true));
        check("tasting works again after the cooldown", cookies.getCount() == 3, cookies.getCount());
        //? if neoforge {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract.class,
                e -> { if (blockInteractions) e.setCanceled(true); });
        //?} elif forge {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false,
                net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract.class, e -> { if (blockInteractions) e.setCanceled(true); });
        *///?}
        //? if !fabric {
        LivingEntity other = on(() -> spawn("wolf", "Owner:" + STRANGER, p));
        run(() -> { blockInteractions = true; interact(tester, other, cookies, true); blockInteractions = false; });
        check("a cancelled EntityInteract event blocks tasting", on(() -> cookies.getCount() == 3 && !GuestNotes.of(other).has(GuestNotes.FED)), cookies.getCount());
        run(() -> interact(tester, other, cookies, true));
        check("the same tasting works without the cancelled event", on(() -> cookies.getCount() == 2 && GuestNotes.of(other).has(GuestNotes.FED)), cookies.getCount());
        run(other::discard);
        //?}
        run(() -> { wolf.discard(); tester.getInventory().clearContent(); });
    }

    static void reload() throws Exception {
        Item made = item("poisonous_potato");
        check("no recipe, no clues", on(() -> Dishes.ingredients(level, made).isEmpty()));
        Path pack = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR).resolve("selftest");
        //? if >=26.1 {
        /*String dir = "recipe", ingredients = "[\"minecraft:potato\",\"minecraft:spider_eye\"]", result = "id", format = "\"min_format\":1,\"max_format\":999";
        *///?} elif >=1.21 {
        String dir = "recipe", ingredients = "[{\"item\":\"minecraft:potato\"},{\"item\":\"minecraft:spider_eye\"}]", result = "id", format = "\"pack_format\":48";
        //?} else {
        /*String dir = "recipes", ingredients = "[{\"item\":\"minecraft:potato\"},{\"item\":\"minecraft:spider_eye\"}]", result = "item", format = "\"pack_format\":15";
        *///?}
        Files.createDirectories(pack.resolve("data/selftest/" + dir));
        Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"test\"," + format + "}}");
        Files.writeString(pack.resolve("data/selftest/" + dir + "/made.json"), "{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":" + ingredients + ",\"result\":{\"" + result + "\":\"minecraft:poisonous_potato\"}}");
        cmd("reload");
        check("/reload refreshes the clues", until(600, () -> Dishes.ingredients(level, made).size() == 2), on(() -> ids(Dishes.ingredients(level, made))));
        check("tags still work after /reload", on(() -> Dishes.typeOf(level, stack("rabbit_stew", 1)) == FoodType.MEALS && Dishes.typeOf(level, stack("cookie", 1)) == FoodType.SWEETS));
    }

    /** A keepsake as an older version of the mod or a broken tool could have written it. */
    static ItemStack rawKeepsake(Item item, String entity, String name) {
        CompoundTag tag = nbt(entity);
        GuestNotes n = new GuestNotes();
        n.put(GuestNotes.GUEST, account(name).toString());
        Guests.setFavorite(level, n, item("rabbit_stew"));
        n.save(tag);
        CompoundTag data = new CompoundTag();
        data.put("Entity", tag);
        data.putString("Name", name);
        ItemStack s = new ItemStack(item);
        StackData.write(s, data);
        if (Keepsake.read(s) == null) throw new RuntimeException("not a keepsake");
        return s;
    }

    static final String OLD_HORSE = "{id:\"minecraft:horse\",DataVersion:3465,Tame:1b,Temper:0,Variant:0,Age:0,CustomName:'{\"text\":\"Oldie\"}',"
            + "Attributes:[{Name:\"minecraft:generic.movement_speed\",Base:0.31d},{Name:\"minecraft:horse.jump_strength\",Base:0.9d},{Name:\"minecraft:generic.max_health\",Base:28.0d}]}";
    static final String OLD_VILLAGER = "{id:\"minecraft:villager\",DataVersion:3465,Age:0,CustomName:'{\"text\":\"Smith\"}',VillagerData:{profession:\"minecraft:weaponsmith\",level:3,type:\"minecraft:plains\"},"
            + "Offers:{Recipes:[{buy:{id:\"minecraft:emerald\",Count:11b},buyB:{id:\"minecraft:air\",Count:0b},sell:{id:\"minecraft:diamond_sword\",Count:1b,tag:{Damage:0,Enchantments:[{id:\"minecraft:sharpness\",lvl:3s}]}},"
            + "uses:2,maxUses:3,rewardExp:1b,xp:10,priceMultiplier:0.2f,specialPrice:0,demand:0}]}}";

    static void oldKeepsakes() {
        LivingEntity horse = on(() -> (LivingEntity) Compat.load(Keepsake.read(rawKeepsake(ModItems.SADDLE_TAG, OLD_HORSE, "Oldie")).entity(), level));
        check("1.20.1 horse keeps its name", horse != null && horse.getCustomName() != null && horse.getCustomName().getString().equals("Oldie"), horse == null ? null : horse.getCustomName());
        check("1.20.1 horse keeps speed, jump and health", horse != null && horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == 0.31 && horse.getAttributeBaseValue(Attributes.JUMP_STRENGTH) == 0.9 && horse.getAttributeBaseValue(Attributes.MAX_HEALTH) == 28,
                horse == null ? null : horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) + " " + horse.getAttributeBaseValue(Attributes.JUMP_STRENGTH) + " " + horse.getAttributeBaseValue(Attributes.MAX_HEALTH));
        LivingEntity smith = on(() -> (LivingEntity) Compat.load(Keepsake.read(rawKeepsake(ModItems.APRON, OLD_VILLAGER, "Smith")).entity(), level));
        check("1.20.1 villager keeps its trades", on(() -> smith instanceof AbstractVillager v && v.getOffers().size() == 1 && v.getOffers().get(0).getBaseCostA().is(item("emerald")) && v.getOffers().get(0).getBaseCostA().getCount() == 11
                && v.getOffers().get(0).getResult().is(item("diamond_sword")) && v.getOffers().get(0).getResult().isEnchanted()),
                on(() -> smith instanceof AbstractVillager v ? v.getOffers().stream().map(o -> o.getBaseCostA() + " for " + o.getResult()).toList() : "no villager"));
        check("new keepsakes note their version", on(() -> Nbt.integer(Keepsake.read(keepsake("wolf", "Owner:" + STRANGER, "rabbit_stew")).entity(), "DataVersion")) >= 3465,
                on(() -> Nbt.integer(Keepsake.read(keepsake("wolf", "Owner:" + STRANGER, "rabbit_stew")).entity(), "DataVersion")));
    }

    static String goals(Mob m) {
        try {
            java.lang.reflect.Field f = Mob.class.getDeclaredField("goalSelector");
            f.setAccessible(true);
            return ((net.minecraft.world.entity.ai.goal.GoalSelector) f.get(m)).getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList().toString();
        } catch (ReflectiveOperationException e) { return "?"; }
    }

    static String spot(Entity e) { return String.format(Locale.ROOT, "%.2f %.2f %.2f", e.getX(), e.getY(), e.getZ()); }

    /** Rounds of the lured guard. Reports every fight in which the guard has a target but does not hurt it for 80 ticks. */
    static void guardTrace() {
        boolean frozen = !"alive".equals(System.getenv("SELFTEST_VILLAGER"));
        build(3);
        serve(3, on(() -> keepsake("wolf", "Owner:" + STRANGER, "rabbit_stew")), "rabbit_stew");
        run(() -> tp(tester, site(6).getX(), -60, 12));
        time(24000 + 12590);
        if (!until(300, () -> ghost(3) != null)) throw new RuntimeException("no wolf");
        Mob wolf = (Mob) on(() -> ghost(3));
        Vec3 home = Vec3.atCenterOf(site(3));
        if ("still".equals(System.getenv("SELFTEST_VILLAGER"))) {
            // The owner has to be online, or a living wolf sits down.
            run(() -> tp(tester, 262.5, -60, 13));
            Mob living = (Mob) on(() -> spawn("wolf", "Owner:" + nbtUuid(tester), site(3).offset(22, 0, 3)));
            for (Mob w : List.of(wolf, living)) for (double gap : new double[]{1.2, 1.64}) {
                List<Integer> hits = new ArrayList<>();
                for (int n = 0; n < 12; n++) {
                    Mob still = (Mob) on(() -> spawn("zombie", "NoAI:1b,PersistenceRequired:1b", site(3).offset(23, 0, 0)));
                    // Mid-fight: the attack goal is already running when the distance comes about.
                    run(() -> { Compat.moveTo(still, 263.94, -60, 8.5, 0); Compat.moveTo(w, 255.5, -60, 8.5, 270); w.setTarget(still); });
                    until(60, () -> goals(w).contains("MeleeAttackGoal"));
                    run(() -> { Compat.moveTo(w, 263.94 - gap, -60, 8.5, 270); w.setDeltaMovement(Vec3.ZERO); w.getNavigation().moveTo(still, 1.0); });
                    int hit = -1;
                    for (int t = 0; t < 200 && hit < 0; t += 5) { ticks(5); if (on(still::getHealth) < 20) hit = t; }
                    hits.add(hit);
                    run(still::discard);
                    ticks(5);
                }
                out("STILL " + (w == wolf ? "ghost" : "living") + " wolf, gap " + gap + ": no hit within 200 ticks in " + hits.stream().filter(h -> h < 0).count() + " of 12, first hits " + hits);
            }
            return;
        }
        int stalls = 0, kills = 0;
        for (int round = 1; round <= 14; round++) {
            LivingEntity bystander = on(() -> spawn("villager", frozen ? "NoAI:1b" : "", site(3).offset(24, 0, 0)));
            Mob hunter = (Mob) on(() -> spawn("zombie", "PersistenceRequired:1b", site(3).offset(13, 0, 0)));
            run(() -> { hunter.setTarget(bystander); Compat.moveTo(wolf, site(3).getX() - 6, -60, 8.5, 0); });
            float[] hp = {20};
            int since = 0, t = 0;
            for (; t < 700 && on(hunter::isAlive); t += 5) {
                boolean close = on(() -> wolf.getTarget() == hunter && wolf.distanceToSqr(hunter) < 16);
                float now = on(hunter::getHealth);
                since = now != hp[0] || !close ? 0 : since + 5;
                hp[0] = now;
                if (since >= 80 && since <= 100) {
                    if (since == 80) stalls++;
                    out("STALL round " + round + " t " + t + " hp " + now + on(() -> " wolf " + spot(wolf) + " zombie " + spot(hunter) + " sees " + wolf.getSensing().hasLineOfSight(hunter)
                            + " wolf goals " + goals(wolf) + " zombie goals " + goals(hunter) + " wolf nav " + state(wolf).replaceAll(".*navigating", "")
                            + " hurt time " + hunter.hurtTime + " near " + all(LivingEntity.class, hunter.blockPosition(), 4).stream().map(e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + (e instanceof Mob m && m.isNoAi() ? "(NoAI)" : "") + " " + spot(e)).toList()));
                }
                ticks(5);
            }
            if (on(() -> !hunter.isAlive())) kills++;
            out("ROUND " + round + (on(() -> !hunter.isAlive()) ? " killed at " + t : " alive after " + t + " hp " + hp[0]) + " villager " + on(bystander::isAlive));
            run(() -> all(Mob.class, site(3), 70).stream().filter(e -> !Ghosts.isGhost(e)).forEach(Entity::discard));
            until(700, () -> wolf.distanceToSqr(home) < 100);
        }
        out("SUMMARY villager " + (frozen ? "immovable" : "normal") + " kills " + kills + "/14 stalls " + stalls);
    }

    static void nightFive() {
        time(5 * 24000 + 1000);
        String o = "Owner:" + STRANGER;
        for (int i = 21; i <= 27; i++) build(i);
        serve(21, on(() -> rawKeepsake(ModItems.SADDLE_TAG, OLD_HORSE, "Oldie")), "rabbit_stew");
        serve(22, on(() -> keepsake("camel", "CustomName:" + name("Sandy"), "rabbit_stew")), "rabbit_stew");
        serve(23, on(() -> rawKeepsake(ModItems.APRON, "{id:\"minecraft:villager\",Offers:\"nope\",VillagerData:5,Attributes:[{Name:\"NOT VALID!\",Base:\"x\"}],Xp:\"a\",CustomName:12}", "Broken")), "rabbit_stew");
        serve(24, on(() -> rawKeepsake(ModItems.COLLAR, "{id:\"minecraft:wolf\",DataVersion:3465,Owner:[I;1],Attributes:{a:1},CollarColor:\"z\",CustomName:'{broken',Variant:5,variant:\"NOT VALID!\",HandItems:7}", "Broken too")), "rabbit_stew");
        serve(25, on(() -> rawKeepsake(ModItems.COLLAR, "{id:\"gonemod:griffin\",Strength:5}", "Griffin")), "rabbit_stew");
        for (int i : new int[]{3, 6, 8, 11}) serve(i, ItemStack.EMPTY, "rabbit_stew");
        // Crops for the farmer: a ripe row, and one plant behind fences.
        cmd("fill " + xyz(site(6).offset(2, 0, 2)) + " " + xyz(site(6).offset(4, 0, 2)) + " minecraft:wheat[age=7]");
        cmd("fill " + xyz(site(6).offset(-8, 0, 2)) + " " + xyz(site(6).offset(-2, 1, 8)) + " minecraft:cobblestone_wall outline");
        cmd("fill " + xyz(site(6).offset(-7, 0, 3)) + " " + xyz(site(6).offset(-3, 1, 7)) + " minecraft:air");
        cmd("setblock " + xyz(site(6).offset(-5, -1, 5)) + " minecraft:farmland[moisture=7]");
        cmd("setblock " + xyz(site(6).offset(-5, 0, 5)) + " minecraft:wheat[age=7]");
        // What a spirit must leave alone.
        BlockPos pantry = site(27);
        cmd("setblock " + xyz(pantry.offset(3, 0, 0)) + " minecraft:chest{LootTable:\"minecraft:chests/village/village_plains_house\"}");
        cmd("setblock " + xyz(pantry.offset(-3, 0, 0)) + " minecraft:shulker_box");
        cmd("setblock " + xyz(pantry.offset(0, 0, 3)) + " minecraft:barrel");
        run(() -> { ((Container) level.getBlockEntity(pantry.offset(-3, 0, 0))).setItem(0, stack("bread", 10)); ((Container) level.getBlockEntity(pantry.offset(0, 0, 3))).setItem(0, stack("golden_apple", 5)); });
        rule("mobGriefing", "mob_griefing", false);
        run(() -> tp(tester, site(25).getX() + 0.5, -60, 12.5));
        messages(tester);
        time(5 * 24000 + 12590);
        check("night five: guests arrive", until(400, () -> { for (int i : new int[]{3, 6, 8, 11, 21, 22}) if (ghost(i) == null) return false; return true; }), on(() -> { StringJoiner j = new StringJoiner(","); for (int i : new int[]{3, 6, 8, 11, 21, 22}) if (ghost(i) == null) j.add("" + i); return "missing " + j; }));
        ticks(40);

        check("broken keepsakes do not crash and are kept", on(() -> !table(23).keepsake().isEmpty() && !table(24).keepsake().isEmpty() && !table(25).keepsake().isEmpty() && table(23).dish().isEmpty() && table(24).dish().isEmpty()),
                on(() -> "villager " + (ghost(23) != null) + ", wolf " + (ghost(24) != null)));
        check("a creature from a removed mod does not come, and says so", ghost(25) == null, messages(tester));

        Map<Integer, LivingEntity> guests = new TreeMap<>();
        for (int i : new int[]{3, 6, 8, 11}) guests.put(i, on(() -> ghost(i)));
        Map<Integer, Double> strayed = new TreeMap<>();
        Runnable measure = () -> guests.forEach((i, g) -> strayed.merge(i, Math.sqrt(g.distanceToSqr(Vec3.atCenterOf(site(i)))), Math::max));
        // Where the guard went while it had nothing to fight, and why it went further.
        double[] idle = {0};
        List<String> trail = Collections.synchronizedList(new ArrayList<>());
        LivingEntity dog = guests.get(3);
        Runnable follow = () -> {
            LivingEntity prey = ((Mob) dog).getTarget();
            double d = Math.sqrt(dog.distanceToSqr(Vec3.atCenterOf(site(3))));
            boolean busy = prey != null && prey.isAlive();
            if (!busy && !luring[0] && calmFor[0]++ > 200) idle[0] = Math.max(idle[0], d);
            if (busy) calmFor[0] = 0;
            if (d > 12 && trail.size() < 400) trail.add(dog.tickCount + ":" + Math.round(d) + (busy ? " chasing " + BuiltInRegistries.ENTITY_TYPE.getKey(prey.getType()) + "#" + prey.getId() + " at " + Math.round(Math.sqrt(prey.distanceToSqr(Vec3.atCenterOf(site(3))))) + " hp " + prey.getHealth() : " idle"));
        };
        Thread watch = new Thread(() -> { while (!Thread.interrupted()) { try { run(measure); run(follow); ticks(1); } catch (Throwable t) { return; } } });
        watch.setDaemon(true);
        watch.start();

        // horses, camels and menus
        LivingEntity old = on(() -> ghost(21));
        check("old horse visits with its own speed", on(() -> old.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)) == 0.31 && on(() -> saddled(old)));
        LivingEntity living = on(() -> spawn("horse", "Tame:1b," + o, site(22).offset(0, 0, -8)));
        LivingEntity camel = on(() -> ghost(22));
        run(() -> { tp(tester, living.getX(), living.getY(), living.getZ() + 1); ((AbstractHorse) living).openCustomInventoryScreen(tester); });
        check("control: a living horse opens its inventory", on(() -> tester.containerMenu != tester.inventoryMenu));
        run(() -> { tester.doCloseContainer(); living.discard(); });
        for (LivingEntity mount : List.of(old, camel)) {
            String kind = mount.getName().getString();
            run(() -> { tp(tester, mount.getX(), mount.getY(), mount.getZ() + 1); interact(tester, mount, ItemStack.EMPTY, false); });
            check(kind + ": can be ridden and is saddled", on(() -> tester.getVehicle() == mount && saddled(mount)));
            run(() -> ((AbstractHorse) mount).openCustomInventoryScreen(tester));
            check(kind + ": the saddle cannot be reached", on(() -> tester.containerMenu == tester.inventoryMenu));
            run(tester::stopRiding);
        }

        // farmer and mobGriefing
        ticks(200);
        check("farmer respects mobGriefing", on(() -> prop(site(6).offset(2, 0, 2), "age").equals("7") && prop(site(6).offset(4, 0, 2), "age").equals("7")));
        rule("mobGriefing", "mob_griefing", true);
        check("farmer starts when it is allowed", until(900, () -> !prop(site(6).offset(2, 0, 2), "age").equals("7") && !prop(site(6).offset(4, 0, 2), "age").equals("7")), on(() -> state(ghost(6))));
        check("walls do not stop a ghost farmer", until(600, () -> !prop(site(6).offset(-5, 0, 5), "age").equals("7")), on(() -> state(ghost(6))));

        // guards
        LivingEntity wolf = on(() -> ghost(3));
        List<LivingEntity> spared = on(() -> List.of(spawn("zombified_piglin", "PersistenceRequired:1b", site(3).offset(5, 0, 2)),
                spawn("zombie", "PersistenceRequired:1b,CustomName:" + name("Bob"), site(3).offset(5, 0, 0)),
                spawn("zombie_villager", "PersistenceRequired:1b,ConversionTime:3000", site(3).offset(5, 0, -2))));
        boolean[] aimed = {false};
        for (int i = 0; i < 40; i++) { ticks(5); aimed[0] |= on(() -> ((Mob) wolf).getTarget() != null); }
        check("guards spare neutral, named and healing monsters", !aimed[0] && on(() -> spared.stream().allMatch(e -> e.isAlive() && e.getHealth() == e.getMaxHealth())), on(() -> spared.stream().map(LivingEntity::getHealth).toList()));
        run(() -> spared.forEach(Entity::discard));
        LivingEntity zombie = on(() -> spawn("zombie", "PersistenceRequired:1b", site(3).offset(5, 0, 0)));
        out("TRAIL new zombie #" + zombie.getId() + " wolf " + on(() -> state(wolf)) + " mobs around " + on(() -> all(Mob.class, site(3), 40).stream().filter(e -> !Ghosts.isGhost(e)).map(e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + "#" + e.getId() + "@" + e.blockPosition().toShortString()).toList()));
        check("control: the same guard attacks a plain zombie", until(500, () -> !zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth() - 0.5f), on(() -> state(wolf)));
        run(zombie::discard);
        // A zombie on its way to a villager draws the guard out of its area. That is fine, as long as it comes back.
        // The villager is a normal one: an immovable villager pins the zombie in place, and vanilla wolves may stop just out of reach of a target that never moves.
        luring[0] = true;
        LivingEntity bystander = on(() -> spawn("villager", "", site(3).offset(24, 0, 0)));
        LivingEntity hunter = on(() -> spawn("zombie", "PersistenceRequired:1b,Health:20f", site(3).offset(13, 0, 0)));
        run(() -> { ((Mob) hunter).setTarget(bystander); Compat.moveTo(wolf, site(3).getX() - 6, -60, 8.5, 0); });
        double[] lured = {0};
        boolean fought = until(1000, () -> { lured[0] = Math.max(lured[0], Math.sqrt(wolf.distanceToSqr(Vec3.atCenterOf(site(3))))); return !hunter.isAlive(); });
        check("guard follows a zombie that hunts a villager and kills it", fought, on(() -> "furthest " + lured[0] + ", zombie hp " + hunter.getHealth()));
        run(() -> { hunter.discard(); bystander.discard(); });
        // Guests stroll home at about one block per second.
        int left = server.getTickCount();
        boolean home = until(1500, () -> wolf.distanceToSqr(Vec3.atCenterOf(site(3))) < 100);
        check("guard returns to its table afterwards", home, "from " + Math.round(lured[0]) + " blocks in " + (server.getTickCount() - left) + " ticks, " + on(() -> state(wolf)));

        // spirits
        run(() -> HungrySpirit.summon(level, pantry));
        HungrySpirit spirit = on(() -> all(HungrySpirit.class, pantry, 16).get(0));
        ticks(350);
        check("spirits leave loot chests, shulker boxes and golden apples alone", on(() -> spirit.getMainHandItem().isEmpty() && ((Container) level.getBlockEntity(pantry.offset(-3, 0, 0))).getItem(0).getCount() == 10
                && ((Container) level.getBlockEntity(pantry.offset(0, 0, 3))).getItem(0).getCount() == 5), on(() -> spirit.getMainHandItem()));
        check("the loot chest still holds its loot table", on(() -> Compat.isUnopenedLoot(level.getBlockEntity(pantry.offset(3, 0, 0)))));
        run(() -> ((Container) level.getBlockEntity(pantry.offset(0, 0, 3))).setItem(5, stack("bread", 3)));
        check("control: the same spirit takes bread from the barrel", until(600, () -> spirit.getMainHandItem().is(item("bread"))), on(() -> spirit.getMainHandItem()));

        // parrot
        watch.interrupt();
        out("TRAIL " + trail);
        LivingEntity parrot = guests.get(11);
        check("guests stay near their table", on(() -> guests.values().stream().noneMatch(Entity::isRemoved) && strayed.entrySet().stream().allMatch(e -> e.getKey() == 3 || e.getValue() < 20) && idle[0] < 16), on(() -> "furthest " + strayed + ", guard without a target " + idle[0] + ", parrot " + state(parrot)));
        ServerPlayer pirate = on(() -> join("Pirate"));
        run(() -> { tp(pirate, parrot.getX(), parrot.getY(), parrot.getZ()); pirate.setOnGround(true); });
        check("a ghost parrot stays off shoulders", on(() -> !((ShoulderRidingEntity) parrot).setEntityOnShoulder(pirate) && !parrot.isRemoved()));
        LivingEntity tame = on(() -> spawn("parrot", o, parrot.blockPosition()));
        check("control: a living parrot sits on a shoulder", on(() -> ((ShoulderRidingEntity) tame).setEntityOnShoulder(pirate) && tame.isRemoved()));
        run(() -> server.getPlayerList().remove(pirate));
        run(() -> { tp(tester, parrot.getX(), parrot.getY(), parrot.getZ() + 2); tester.removeAllEffects(); tester.setHealth(8); tester.getFoodData().setFoodLevel(10); });
        int given = 0;
        boolean had = false;
        for (int i = 0; i < 420; i++) {
            run(() -> { tester.doTick(); if (tester.distanceToSqr(parrot) > 100) tp(tester, parrot.getX(), parrot.getY(), parrot.getZ() + 2); });
            boolean has = on(() -> !tester.getActiveEffects().isEmpty() && tester.getActiveEffects().stream().anyMatch(e -> e.getDescriptionId().contains("regeneration")));
            if (has && !had) given++;
            had = has;
            ticks(1);
        }
        int rounds = given;
        check("company heals a hurt player", on(() -> tester.getHealth()) >= 13, on(() -> "8.0 -> " + tester.getHealth() + ", effect given " + rounds + " times"));
        check("the effect is given again after it ran out", rounds >= 2, rounds);
        run(() -> { tester.setHealth(20); tester.getFoodData().setFoodLevel(20); tester.removeAllEffects(); });

        // lightning
        LivingEntity shopkeeper = on(() -> ghost(8));
        LivingEntity villager = on(() -> spawn("villager", "", site(8).offset(12, 0, 0)));
        run(() -> {
            net.minecraft.world.entity.LightningBolt bolt = (net.minecraft.world.entity.LightningBolt) Compat.load(nbt("{id:\"minecraft:lightning_bolt\"}"), level);
            Compat.moveTo(bolt, shopkeeper.getX(), shopkeeper.getY(), shopkeeper.getZ(), 0);
            shopkeeper.thunderHit(level, bolt);
            villager.thunderHit(level, bolt);
        });
        check("lightning does not turn a ghost into a witch", on(() -> !shopkeeper.isRemoved() && Ghosts.isGhost(shopkeeper)));
        check("control: a living villager becomes a witch", on(() -> villager.isRemoved() && all(net.minecraft.world.entity.monster.Witch.class, site(8), 24).size() == 1));
        run(() -> all(net.minecraft.world.entity.monster.Witch.class, site(8), 24).forEach(Entity::discard));

        // leaving late
        LivingEntity late = on(() -> {
            CompoundTag t = Compat.save(parrot);
            t.putString("id", "minecraft:parrot");
            t.remove("UUID");
            GuestNotes n = GuestNotes.of(t);
            n.put(GuestNotes.LEAVES_AT, level.getGameTime() - 9000);
            n.save(t);
            LivingEntity e = (LivingEntity) Compat.load(t, level);
            level.addFreshEntity(e);
            return e;
        });
        check("a ghost that missed dawn is back for a moment", on(() -> !late.isRemoved() && Times.isNight(level)));
        ticks(45);
        check("and leaves at once, even at night", on(() -> late.isRemoved() && !parrot.isRemoved() && Times.isNight(level)));
        run(() -> tp(tester, site(26).getX() + 0.5, -60, 12.5));
        time(5 * 24000 + 23100);
        rule("doDaylightCycle", "advance_time", false);
        serve(26, on(() -> keepsake("wolf", o, "rabbit_stew")), "rabbit_stew");
        check("guest comes while the clock stands still", until(120, () -> ghost(26) != null));
        LivingEntity frozen = on(() -> ghost(26));
        ticks(150);
        check("it stays as long as the night would last", on(() -> !frozen.isRemoved()));
        ticks(200);
        check("and then leaves although the sun never rises", on(() -> frozen.isRemoved() && Times.isNight(level)), on(() -> "ticks until dawn " + Times.ticksUntilDawn(level)));
        rule("doDaylightCycle", "advance_time", true);
        time(6 * 24000 + 1000);
    }

    static void feastNight() {
        BlockPos hall = site(20);
        for (int i = 0; i < 4; i++) {
            BlockPos t = hall.offset(i * 2 - 3, 0, 0);
            cmd("setblock " + xyz(t) + " departeddelight:memorial_table");
            String kind = new String[]{"wolf", "cat", "horse", "parrot"}[i];
            run(() -> { use(tester, t, keepsake(kind, "Tame:1b,Owner:" + STRANGER, "cooked_cod")); });
        }
        cmd("setblock " + xyz(hall.offset(0, 0, 4)) + " minecraft:cake");
        String[][] feasts = fd ? new String[][]{{"roast_chicken_block", "servings", "3"}, {"apple_pie", "bites", "1"}, {"stuffed_pumpkin_block[servings=1]", "servings", "none:minecraft:air"}, {"rice_roll_medley_block", "servings", "7"}} : new String[0][];
        for (int i = 0; i < feasts.length; i++) {
            BlockPos t = site(i + 3).offset(0, 0, -14);
            cmd("setblock " + xyz(t) + " departeddelight:memorial_table");
            cmd("setblock " + xyz(t.offset(6, 1, 0)) + " farmersdelight:" + feasts[i][0]);
            run(() -> use(tester, t, keepsake("wolf", "Owner:" + STRANGER, "cooked_cod")));
        }
        run(() -> tp(tester, hall.getX() + 0.5, -60, 14));
        messages(tester);
        time(8 * 24000 + 12590);
        check("full moon", on(() -> Times.isFullMoon(level)));
        check("a cake calls everyone at the table", until(600, () -> Ghosts.near(level, hall, 16).size() == 4), on(() -> Ghosts.near(level, hall, 16).size() + " " + messages(tester)));
        check("each guest eats one slice", on(() -> prop(hall.offset(0, 0, 4), "bites")).equals("4"), on(() -> prop(hall.offset(0, 0, 4), "bites")));
        check("full house advancement", on(() -> hasAdvancement(tester, "full_house")));
        check("a feast does not reveal the favorite", on(() -> !Keepsake.read(table(hall.offset(-3, 0, 0)).keepsake()).notes().has(GuestNotes.FAVORITE_KNOWN)));
        check("guests rest after a feast", on(() -> Keepsake.read(table(hall.offset(-3, 0, 0)).keepsake()).nightsToRest(level)) == 3);
        for (int i = 0; i < feasts.length; i++) {
            BlockPos t = site(i + 3).offset(0, 0, -14);
            String got = on(() -> prop(t.offset(6, 1, 0), "servings").startsWith("none") ? prop(t.offset(6, 1, 0), "bites") : prop(t.offset(6, 1, 0), "servings"));
            check("feast " + feasts[i][0], got.equals(feasts[i][2]) && on(() -> !Ghosts.near(level, t, 10).isEmpty()), got);
        }
        BlockPos early = site(28);
        cmd("setblock " + xyz(early) + " departeddelight:memorial_table");
        cmd("setblock " + xyz(early.offset(3, 0, 0)) + " minecraft:cake");
        run(() -> { tp(tester, early.getX() + 0.5, -60, 12.5); use(tester, early, keepsake("wolf", "Owner:" + STRANGER, "cooked_cod")); });
        ticks(35);
        run(() -> { tester.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); tester.gameMode.destroyBlock(early); });
        ticks(100);
        check("breaking the table while a feast guest is on the way loses nothing", on(() -> prop(early.offset(3, 0, 0), "bites").equals("0") && Ghosts.near(level, early, 16).isEmpty()
                && drops(early, 4, "departeddelight:collar") == 1 && drops(early, 4, "departeddelight:memorial_table") == 1), on(() -> prop(early.offset(3, 0, 0), "bites") + " " + dropsText(early, 4)));
        BlockPos last = site(29);
        cmd("setblock " + xyz(last) + " departeddelight:memorial_table");
        cmd("setblock " + xyz(last.offset(2, 0, 0)) + " departeddelight:memorial_table");
        cmd("setblock " + xyz(last.offset(1, 0, 3)) + " minecraft:cake[bites=6]");
        run(() -> { tp(tester, last.getX() + 0.5, -60, 12.5); use(tester, last, keepsake("wolf", "Owner:" + STRANGER, "cooked_cod")); use(tester, last.offset(2, 0, 0), keepsake("wolf", "Owner:" + STRANGER, "cooked_cod")); });
        ticks(160);
        check("the last slice feeds one guest, the other may come back", on(() -> Ghosts.near(level, last, 16).size() == 1 && block(last.offset(1, 0, 3)).equals("minecraft:air")
                && Keepsake.read(table(last).keepsake()).nightsToRest(level) + Keepsake.read(table(last.offset(2, 0, 0)).keepsake()).nightsToRest(level) == 3),
                on(() -> Ghosts.near(level, last, 16).size() + " guests, rest " + Keepsake.read(table(last).keepsake()).nightsToRest(level) + " and " + Keepsake.read(table(last.offset(2, 0, 0)).keepsake()).nightsToRest(level)));
        time(8 * 24000 + 23500);
        ticks(60);
        check("dawn after the feast", on(() -> Ghosts.near(level, hall, 40).isEmpty()));
    }
}
