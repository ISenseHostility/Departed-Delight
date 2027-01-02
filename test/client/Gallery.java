package com.isensehostility.departeddelight.devtest;
//? if =1.21.1 {

import com.isensehostility.departeddelight.entity.HungrySpirit;
import com.isensehostility.departeddelight.guest.*;
import com.isensehostility.departeddelight.registry.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static com.isensehostility.departeddelight.devtest.Shots.*;

final class Gallery {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final String ONLY = System.getenv().getOrDefault("ONLY", "abcde");
    static int Z;

    static void b(double x, double y, double z, String block) { cmd("setblock " + (int) x + " " + (int) (y - 60) + " " + (int) (Z + z) + " " + block); }
    static void fill(int x, int y, int z, int x2, int y2, int z2, String block) { cmd("fill " + x + " " + (y - 60) + " " + (Z + z) + " " + x2 + " " + (y2 - 60) + " " + (Z + z2) + " " + block); }
    static void feature(String f, int x, int z) { cmd("place feature minecraft:" + f + " " + x + " -60 " + (Z + z)); }
    static void view(double x, double y, double z, double tx, double ty, double tz) { look(x, y - 60 - 1.62, Z + z, tx, ty - 60, Z + tz); }
    static LivingEntity g(String nbt, String name, double x, double y, double z, float yaw) { return ghost(nbt, name, x, y - 60, Z + z, yaw, false); }
    static LivingEntity sit(LivingEntity e) { ((TamableAnimal) e).setInSittingPose(true); return e; }
    static LivingEntity head(LivingEntity e, float yaw, float pitch) { e.setYHeadRot(yaw); e.setXRot(pitch); return e; }
    static LivingEntity player(double x, double z, float yaw) {
        LivingEntity d = Ghosts.summon(level(), BlockPos.containing(x, -60, Z + z), Keepsake.read(Keepsake.ofPlayer(level(), serverPlayer())), true, false);
        pose(d, x, -60, Z + z, yaw); return d;
    }
    static void meadow() {
        for (int i = 0; i < 3; i++) { feature("patch_grass", 6 + i * 3, -6 + i * 6); feature("flower_meadow", 8 + i * 2, 5 - i * 5); }
        feature("patch_tall_grass", 12, 0);
    }
    static void post(int x, int z) { b(x, 0, z, "spruce_fence"); b(x, 1, z, "lantern"); }
    /** Removes a table without dropping what lies on it. */
    static void untable(int x, int z) { srv(() -> { var be = level().getBlockEntity(new BlockPos(x, -60, Z + z)); if (be != null) { set(be, "keepsake", ItemStack.EMPTY); set(be, "dish", ItemStack.EMPTY); } level().removeBlock(new BlockPos(x, -60, Z + z), false); }); }
    static void cut(String name) { step(5, () -> Shots.shot(name)); }
    static void scene(String id, int z, Runnable build, Runnable guests, Runnable view) {
        if (!ONLY.contains(id)) return;
        step(50, () -> { Z = z; cam(0, -58, Z, -90, 10); }); step(5, () -> Shots.kill());
        step(30, build); step(25, guests); step(110, view);
    }

    static void script() {
        step(20, () -> { MC.options.fov().set(50); MC.options.gamma().set(0.8); cmd("time set 13350", "gamerule randomTickSpeed 0"); });

        scene("a", 0, () -> {
            fill(2, -1, -2, 6, -1, 2, "podzol"); fill(3, -1, -1, 5, -1, 1, "moss_block"); b(2, -1, -2, "grass_block"); b(6, -1, 2, "grass_block"); b(2, -1, 2, "grass_block");
            feature("cherry", 10, -5); feature("oak", 15, 12); feature("birch", 14, -9); feature("fancy_oak", 15, 8);  feature("spruce", 18, 8); feature("cherry", 11, 8);
            meadow();
            for (int z = -6; z <= 7; z++) b(8, 0, z, "spruce_fence[north=true,south=true]");
            b(8, 1, -3, "lantern"); b(8, 1, 3, "lantern");
            b(5, 0, -2, "mossy_cobblestone_wall"); b(5, 1, -2, "candle[candles=3,lit=true]"); b(6, 0, 3, "mossy_cobblestone_wall"); b(6, 1, 3, "candle[candles=2,lit=true]"); b(3, 0, 3, "candle[candles=3,lit=true]");
            b(3, 0, -2, "candle[candles=4,lit=true]"); b(6, 0, -1, "candle[candles=2,lit=true]"); b(6, 0, 1, "azure_bluet"); b(5, 0, -3, "blue_orchid"); b(4, 0, -3, "azure_bluet"); b(6, 0, -3, "poppy"); b(5, 0, 4, "azure_bluet"); b(7, 0, 3, "allium"); fill(-1, 0, -4, 3, 1, 2, "air"); fill(3, 0, -1, 7, 1, 2, "air"); b(3, 0, -2, "candle[candles=4,lit=true]"); b(6, 0, -1, "candle[candles=2,lit=true]"); b(7, 0, 1, "azure_bluet"); b(7, 0, -1, "fern"); b(7, 0, 2, "dandelion"); b(3, 0, 3, "candle[candles=3,lit=true]");
        }, () -> srv(() -> {
            head(sit(g(o(WOLF), "Rex", 4.5, 0, 1.75, 95)), 112, 4);
        }), () -> view(1.2, 2.0, 0.2, 4.9, 0.98, 1.05));
        if (ONLY.contains("a")) {
            Runnable t = () -> srv(() -> table(4, -60, 0, "west", keepsake(o(WOLF), "Rex"), item("farmersdelight:beef_stew")));
            step(6, t); cut("ghost_wolf"); step(3, () -> untable(4, 0)); step(30, () -> view(1.5, 2.05, -0.7, 4.8, 0.95, 1.1)); step(6, t); cut("ghost_wolf2");
            step(3, () -> untable(4, 0)); step(30, () -> view(1.3, 1.9, 1.5, 4.9, 1.0, 0.75)); step(6, t); cut("ghost_wolf3"); step(3, () -> untable(4, 0));
        }

        scene("b", 60, () -> {
            fill(3, -1, -5, 11, -1, 5, "farmland[moisture=7]"); fill(3, -1, 0, 11, -1, 0, "water");
            fill(3, 0, -5, 11, 0, -4, "farmersdelight:cabbages[age=7]"); fill(3, 0, -3, 11, 0, -1, "wheat[age=7]"); fill(3, 0, 1, 11, 0, 2, "carrots[age=7]"); fill(3, 0, 3, 11, 0, 5, "wheat[age=7]");
            b(5, 0, -2, "wheat[age=3]"); b(6, 0, -2, "wheat[age=2]"); b(4, 0, 1, "carrots[age=2]"); b(7, 0, 2, "carrots[age=3]");
            for (int x = 3; x <= 12; x++) { b(x, 0, -6, "oak_fence[east=true,west=true]"); b(x, 0, 6, "oak_fence[east=true,west=true]"); }
            for (int z = -6; z <= 6; z++) b(12, 0, z, "oak_fence[north=true,south=true]");
            b(12, 1, -4, "lantern"); b(12, 1, 2, "lantern"); b(7, 1, 6, "lantern"); b(7, 1, -6, "lantern"); b(3, 1, 6, "jack_o_lantern[facing=west]");
            cmd("place template minecraft:village/plains/houses/plains_small_house_1 16 -60 " + (Z - 7) + " clockwise_90");
            feature("oak", 15, 6); feature("fancy_oak", 20, 9); feature("birch", 17, -12); feature("oak", 26, 12); feature("spruce", 22, -14); feature("oak", 14, -10);
            b(11, 0, 0, "composter[level=6]");
        }, () -> srv(() -> {
            head(g(FARMER, null, 6.2, -0.06, -1.9, 60), 75, 12);
        }), () -> view(0.9, 1.8, 1.5, 6.5, 1.25, -1.0));
        if (ONLY.contains("b")) { cut("ghost_farmer"); step(30, () -> view(1.9, 1.5, 0.9, 6.4, 1.3, -1.3)); cut("ghost_farmer2"); }

        scene("c", 120, () -> {
            fill(3, -1, -5, 9, -1, 5, "grass_block"); fill(5, 0, -3, 5, 0, 3, "spruce_slab[type=top]"); for (int z : new int[]{-3, 0, 3}) b(5, 0, z, "stripped_spruce_log");
            b(5, 1, -3, "candle[candles=3,lit=true]"); b(5, 1, -2, "farmersdelight:roast_chicken_block[facing=west]"); b(5, 1, -1, "farmersdelight:stuffed_pumpkin_block"); b(5, 1, 0, "candle[candles=4,lit=true]");
            b(5, 1, 1, "farmersdelight:honey_glazed_ham_block[facing=west]"); b(5, 1, 2, "farmersdelight:shepherds_pie_block[facing=west]"); b(5, 1, 3, "candle[candles=2,lit=true]");
            for (int z : new int[]{-6, -2, 2, 6}) { b(10, 0, z, "spruce_fence"); b(10, 1, z, "spruce_fence"); b(10, 2, z, "lantern"); }
            feature("cherry", 14, -8); feature("cherry", 13, 9); feature("oak", 20, 13); feature("spruce", 24, -5); feature("birch", 18, -14); feature("fancy_oak", 24, 6);
            meadow(); fill(6, 0, -5, 8, 1, 5, "air"); fill(0, 0, -5, 4, 1, 5, "air");
            b(3, 0, 4, "candle[candles=3,lit=true]"); b(3, 0, -4, "candle[candles=3,lit=true]"); b(2, 0, 3, "azure_bluet"); b(2, 0, -3, "azure_bluet");
        }, () -> srv(() -> {
            g(LIBRARIAN, null, 7, 0, -1.8, 90); g(FARMER, null, 7, 0, 1.3, 90); player(7, -0.2, 90);
            sit(g(o(WOLF), "Rex", 3.3, 0, 0.6, 100)); sit(g(o(CAT), null, 3.0, 0, -0.6, 75)); g(o(SADDLED), null, 8.2, 0, 3.9, 100); g(o(LLAMA), null, 8.6, 0, -4, 80);
        }), () -> view(-1.6, 2.15, 0.1, 5, 1.35, 0));
        if (ONLY.contains("c")) {
            Runnable t = () -> srv(() -> { table(3, -60, Z + 2, "west", keepsake(o(WOLF), "Rex"), ItemStack.EMPTY); table(3, -60, Z - 2, "west", keepsake(FARMER, null), ItemStack.EMPTY); });
            Runnable u = () -> { untable(3, 2); untable(3, -2); };
            step(6, t); cut("feast_night"); step(3, u); step(30, () -> view(-0.9, 1.9, -2.2, 5, 1.3, 0.3)); step(6, t); cut("feast_night2"); step(3, u);
            step(30, () -> view(-0.8, 2.3, 1.2, 5, 1.25, -0.1)); step(6, t); cut("feast_night3"); step(3, u);
        }

        if (ONLY.contains("d")) {
            step(50, () -> { Z = 180; cam(0, -58, Z, -90, 10); });
            step(20, () -> {
                fill(-10, -1, -1, 50, -1, 1, "dirt_path");
                String[] t = {"cherry", "oak", "birch", "fancy_oak", "cherry", "spruce"};
                for (int i = 0; i < 9; i++) { feature(t[i % 6], 4 + i * 6, -6 - i % 3 * 2); feature(t[(i + 3) % 6], 2 + i * 6, 7 + i % 2 * 3); post(4 + i * 6, -5); post(7 + i * 6, 5); }
                for (int i = 0; i < 7; i++) { feature("patch_grass", 4 + i * 7, -5); feature("flower_meadow", 6 + i * 7, 5); feature("patch_grass", 2 + i * 7, 8); }
            });
            step(20, () -> { cmd("gamemode creative"); cam(2, -60, Z + 0.5, -90, 0); MC.player.getAbilities().flying = false; });
            step(20, () -> srv(() -> {
                LivingEntity h = Ghosts.summon(level(), BlockPos.containing(4, -60, Z), Keepsake.read(keepsake(o(HORSE), "Star")), true, false);
                com.isensehostility.departeddelight.util.Compat.moveTo(h, 4, -60, Z + 0.5, -90); serverPlayer().startRiding(h, true);
            }));
            step(10, () -> { MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); MC.player.setYRot(-90); MC.options.keyUp.setDown(true); offset = new Vec3(3.4, 0.5, 3.1); });
            step(30, () -> {});
            for (int i = 0; i < 4; i++) { cut("ghost_horse" + i); step(6, () -> {}); }
            step(5, () -> offset = new Vec3(3.2, 0.5, -3.3)); for (int i = 4; i < 8; i++) { cut("ghost_horse" + i); step(6, () -> {}); }
            step(10, () -> { MC.options.keyUp.setDown(false); offset = null; MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); cmd("ride @s dismount"); });
            step(10, () -> cmd("gamemode spectator"));
        }

        scene("e", 240, () -> {
            fill(-3, -1, -5, 8, 5, 5, "spruce_planks"); fill(-2, 0, -4, 7, 4, 4, "air"); fill(7, 0, -4, 7, 4, 4, "stripped_spruce_log"); fill(7, 1, -2, 7, 2, 2, "barrel[facing=west]");
            fill(7, 0, -3, 7, 3, -3, "spruce_log"); fill(7, 0, 3, 7, 3, 3, "spruce_log");
            b(7, 1, 1, "farmersdelight:carrot_crate"); b(7, 1, 0, "farmersdelight:cabbage_crate"); b(7, 2, -1, "farmersdelight:tomato_crate"); b(7, 2, 2, "farmersdelight:onion_crate"); fill(7, 3, -2, 7, 3, 2, "spruce_slab[type=bottom]");
            
            fill(-2, 0, 4, 7, 0, 4, "farmersdelight:rice_bale"); b(6, 0, -3, "farmersdelight:straw_bale"); b(6, 1, -3, "farmersdelight:straw_bale"); b(6, 0, -4, "farmersdelight:potato_crate"); b(6, 0, 3, "farmersdelight:beetroot_crate"); b(6, 1, 3, "candle[candles=3,lit=true]");
            b(5, 0, 0, "chest[facing=west]"); b(4, 4, -2, "lantern[hanging=true]"); b(4, 4, 3, "lantern[hanging=true]");
        }, () -> {
            srv(() -> {
                String[] food = {"farmersdelight:apple_pie", "farmersdelight:hamburger", "minecraft:bread"}; double[][] at = {{4.9, 1.1, 0.3, 35}, {3.9, 1.55, 2.0, 150}, {4.4, 1.75, -1.75, 20}};
                for (int i = 0; i < 3; i++) {
                    HungrySpirit s = new HungrySpirit(ModEntities.hungrySpirit(), level()); pose(s, at[i][0], at[i][1] - 60, Z + at[i][2], (float) at[i][3]); s.setNoGravity(true);
                    s.setItemSlot(EquipmentSlot.MAINHAND, item(food[i])); level().addFreshEntity(s);
                }
            });
        }, () -> view(1.2, 1.6, 0.2, 5, 1.25, 0.15));
        if (ONLY.contains("e")) {
            step(30, () -> MC.level.blockEvent(new BlockPos(5, -60, Z), net.minecraft.world.level.block.Blocks.CHEST, 1, 1)); cut("hungry_spirit");
            step(30, () -> view(1.1, 1.4, -1.5, 4.8, 1.25, 0.1)); cut("hungry_spirit2");
        }
    }
    static Vec3 offset;
}
//?}
