package com.katanaslendarias.client;

import com.katanaslendarias.KatanasLendarias;
import com.katanaslendarias.combat.KLAnimations;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Development-only visual test: runs only when the JVM is started with -Dkatanaslendarias.autotest=true
 * (the "testClient" Gradle run). Equips each katana, spawns dummies, plays the moves and saves screenshots.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID, value = Dist.CLIENT)
public final class DevAutoTest {
    private static final boolean ENABLED = Boolean.getBoolean("katanaslendarias.autotest");
    private static final List<Step> STEPS = new ArrayList<>();
    private static String current = "";
    private static boolean wasFilm;
    private static int after = -5;
    private static int tick = -1;
    private static int next;

    private record Step(int at, Runnable action) {
    }

    private DevAutoTest() {
    }

    private static void at(int t, Runnable r) {
        STEPS.add(new Step(t, r));
    }

    private static void cmd(String c) {
        Minecraft.getInstance().player.connection.sendCommand(c);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "kl_" + name + ".png", mc.getMainRenderTarget(), msg -> {
        });
    }

    private static void play(Supplier<AnimationManager.AnimationAccessor<?>> anim) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(sp, ServerPlayerPatch.class);
            if (patch != null) {
                patch.playAnimationSynchronized((AnimationManager.AnimationAccessor) anim.get(), 0.0F);
            }
        });
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    private static int idxOf(String k) {
        return java.util.Arrays.asList(System.getProperty("kl.katanas", "lunar").split(",")).indexOf(k.replace("_katana", ""));
    }

    private static void dummies() {
        cmd("kill @e[type=!player]");
        cmd("summon zombie ^ ^ ^6 {NoAI:1b,PersistenceRequired:1b}");
        cmd("summon zombie ^2.5 ^ ^7 {NoAI:1b,PersistenceRequired:1b}");
        cmd("summon zombie ^-2.5 ^ ^7 {NoAI:1b,PersistenceRequired:1b}");
        cmd("summon husk ^1 ^ ^10 {NoAI:1b,PersistenceRequired:1b}");
        cmd("summon husk ^-1 ^ ^10 {NoAI:1b,PersistenceRequired:1b}");
    }

    private static void build() {
        at(10, () -> {
            Minecraft.getInstance().options.pauseOnLostFocus = false;
            cmd("gamemode survival");
            cmd("effect give @s minecraft:saturation 9999 10 true");
            cmd("effect give @s minecraft:resistance infinite 4 true");
            cmd("time set 6000");
            cmd("weather clear");
            cmd("gamerule doDaylightCycle false");
            cmd("gamerule doMobSpawning false");
            cmd("spreadplayers 3000 3000 0 1 false @s");
            cmd("effect give @s minecraft:fire_resistance 9999 0 true");
            Minecraft.getInstance().options.hideGui = false;
        });
        at(20, () -> {
            LocalPlayerPatch patch = EpicFightCapabilities.getEntityPatch(Minecraft.getInstance().player, LocalPlayerPatch.class);
            if (patch != null) {
                patch.toEpicFightMode(true);
            }
        });
        int t = 90;
        at(25, () -> {
            Minecraft mc = Minecraft.getInstance();
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                boolean book = sp.getInventory().items.stream().anyMatch(i -> i.is(net.minecraft.world.item.Items.WRITTEN_BOOK));
                var rm = server.getRecipeManager();
                KatanasLendarias.LOGGER.info("KLTEST book={} t1vanguard={} t3astral={} core={} vanillaHidden={}", book,
                    rm.byKey(KatanasLendarias.id("storm_katana_vanguard")).isPresent(),
                    rm.byKey(KatanasLendarias.id("legendary_core")).isPresent(),
                    rm.byKey(KatanasLendarias.id("aurum_katana_astral_forging")).isPresent(),
                    rm.byKey(KatanasLendarias.id("aurum_katana")).isPresent());
            });
        });
        String sets = System.getProperty("kl.sets", "");
        if (sets.equals("photo")) {
            photos(t);
            return;
        }
        if (!sets.isEmpty()) {
            samurai(t, sets.split(","));
            return;
        }
        if (Boolean.getBoolean("kl.photo")) {
            at(15, () -> Minecraft.getInstance().getWindow().setWindowed(1920, 1080));
        }
        String[] katanas = System.getProperty("kl.katanas", "lunar").split(",");
        for (int i = 0; i < katanas.length; i++) {
            katanas[i] += "_katana";
        }
        int idx = 0;
        for (String k : katanas) {
            final int base = t;
            final int spot = 20000 + (int) (System.currentTimeMillis() / 1000 % 5000) * 40 + (idx++) * 400;
            String dim = System.getProperty("kl.dimension", "");
double ring = idxOf(k) * Math.PI / 4 + 0.4;
            String at = dim.isEmpty() ? spot + " " + spot : (int) (640 * Math.cos(ring)) + " " + (int) (640 * Math.sin(ring));
            at(base - 30, () -> cmd("execute in " + (dim.isEmpty() ? "minecraft:overworld" : dim) + " run spreadplayers " + at + " 0 50 false @s"));
            if (k.equals(katanas[0])) {
                // control pictures: the same place without any effect
                at(base + 2, () -> shot("control_ground"));
                at(base + 3, () -> cmd("tp @s ~ ~70 ~ 0 50"));
                at(base + 8, () -> shot("control_down"));
                at(base + 9, () -> cmd("tp @s ~ ~ ~ 0 5"));
                at(base + 12, () -> shot("control_far"));
                at(base + 13, () -> cmd("spreadplayers ~ ~ 0 10 false @s"));
            }
            final String item = k.contains("#") ? k.substring(0, k.indexOf('#')) : k;
            final String[] times = System.getProperty("kl.times", "").split(",");
            final int no = idx - 1;
            at(base, () -> {
                if (!times[0].isEmpty()) {
                    // the sky moves like in a normal world
                    cmd("time set " + times[no % times.length]);
                    cmd("gamerule doDaylightCycle true");
                }
                cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + item);
                cmd("tp @s ~ ~ ~ 0 0");
                cmd("clear @s minecraft:written_book");
                dummies();
                camera(CameraType.THIRD_PERSON_BACK);
            });
            int[][] plan = {{15, 1}, {45, 2}};
            for (int[] st : plan) {
                final int slot = st[1];
                at(base + st[0], () -> {
                    Minecraft mc = Minecraft.getInstance();
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> com.katanaslendarias.combat.KLPowers.use(server.getPlayerList().getPlayer(mc.player.getUUID()), slot));
                });
                at(base + st[0] + 12, () -> shot(k + "_power" + slot));
            }
            final com.katanaslendarias.item.Theme theme = com.katanaslendarias.item.Theme.valueOf(item.replace("_katana", "").toUpperCase(java.util.Locale.ROOT));
            at(base + 58, () -> {
                if (com.katanaslendarias.combat.KLAnimations.INNATE.containsKey(theme)) {
                    play(() -> com.katanaslendarias.combat.KLAnimations.INNATE.get(theme));
                }
            });
            at(base + 68, () -> shot(k + "_innate_a"));
            at(base + 84, () -> shot(k + "_innate_b"));
            at(base + 90, DevAutoTest::dummies);
            at(base + 100, () -> {
                Minecraft mc = Minecraft.getInstance();
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                    com.katanaslendarias.combat.KLUltimates.setCharge(sp, 100);
                    com.katanaslendarias.combat.KLUltimates.tryUltimate(sp);
                });
            });
            for (int up = 150; up < 330; up += 5) {
                at(base + up, () -> Minecraft.getInstance().player.setXRot(-22));
            }
            at(base + 200, () -> {
                Minecraft mc = Minecraft.getInstance();
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> KatanasLendarias.LOGGER.info("KLTEST dragons={}", server.overworld().getEntities(net.minecraft.world.entity.EntityType.ENDER_DRAGON, e -> true).size()));
            });
            for (int lg : new int[]{340}) {
                at(base + lg, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                        KatanasLendarias.LOGGER.info("KLTEST {} t+{} fugaPhase={} y={}", k, lg,
                            com.katanaslendarias.compat.GodWandPresence.loaded() ? com.katanaslendarias.compat.GodWandCompat.fugaPhase(sp) : -9, sp.getY());
                    });
                });
            }
            at(base + 132, () -> KatanasLendarias.LOGGER.info("KLTEST {} aiming={} y={}", k, KLHud.aiming(), Minecraft.getInstance().player.getY()));
            at(base + 100, () -> current = k.replace("#", "_"));
            at(base + 145, KLHud::release);
            if (com.katanaslendarias.compat.GodWandPresence.loaded()) {
                for (int sh = 180; sh < 900; sh += 50) {
                    final int n = sh;
                    at(base + sh, () -> shot(k + "_gw_" + n));
                }
            }
            at(base + 440, () -> KatanasLendarias.LOGGER.info("KLTEST {} landed hp={} y={}", k, Minecraft.getInstance().player.getHealth(), Minecraft.getInstance().player.getY()));
            t = base + (item.startsWith("aurum") || item.startsWith("atomic") || item.startsWith("purple") ? 740 : 470);
            if (com.katanaslendarias.compat.GodWandPresence.loaded()) {
                t = base + 960;
            }
        }
        at(t + 10, () -> Minecraft.getInstance().stop());
    }

    private static void server(java.util.function.Consumer<ServerPlayer> r) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> r.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
    }

    /** camera at `deg` around the player (0 = in front), looking at height `look` */
    private static void cam(double deg, double dist, double height, double look, double side) {
        com.katanaslendarias.client.fx.CineCamera.photo = () -> {
            Minecraft mc = Minecraft.getInstance();
            float pt = mc.getTimer().getGameTimeDeltaPartialTick(true);
            var base = mc.player.getPosition(pt);
            double a = Math.toRadians(deg);
            var at = base.add(Math.sin(a) * dist, height, Math.cos(a) * dist);
            var d = base.add(Math.cos(a) * side, look, -Math.sin(a) * side).subtract(at);
            float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
            return new com.katanaslendarias.client.fx.CineCamera.View(at, yaw, pitch, 0);
        };
    }

    private static void wear(String set) {
        for (String[] q : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) {
            cmd("item replace entity @s armor." + q[0] + " with katanaslendarias:" + set + "_" + q[1]);
        }
    }

    /** a flat open spot of the given biome */
    private static void scenery(net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome) {
        server(sp -> {
            var l = sp.server.overworld();
            var hit = l.findClosestBiome3d(b -> b.is(biome), sp.blockPosition(), 6400, 32, 64);
            var c = hit == null ? sp.blockPosition() : hit.getFirst();
            int best = 999, bx = c.getX(), bz = c.getZ();
            for (int dx = -112; dx <= 112; dx += 8) {
                for (int dz = -112; dz <= 112; dz += 8) {
                    int x = c.getX() + dx, z = c.getZ() + dz, lo = 999, hi = -999, trees = 0;
                    for (int i = -9; i <= 9; i += 3) {
                        for (int k = -9; k <= 9; k += 3) {
                            l.getChunk((x + i) >> 4, (z + k) >> 4);
                            int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x + i, z + k), solid = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + i, z + k);
                            trees += top > solid ? 4 : 0;
                            lo = Math.min(lo, solid);
                            hi = Math.max(hi, solid);
                        }
                    }
                    int far = 0;
                    for (int q = 0; q < 24; q++) {
                        int fx = x + (int) (Math.cos(q * 0.2618) * 26), fz = z + (int) (Math.sin(q * 0.2618) * 26);
                        l.getChunk(fx >> 4, fz >> 4);
                        far += l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, fx, fz) > l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) ? 1 : 0;
                    }
                    int score = (hi - lo) * 3 + trees + Math.max(0, 10 - far) * 3 + (l.getFluidState(new net.minecraft.core.BlockPos(x, lo - 1, z)).isEmpty() ? 0 : 60);
                    if (score < best) {
                        best = score;
                        bx = x;
                        bz = z;
                    }
                }
            }
            for (int x = bx - 26; x <= bx + 26; x++) {
                for (int z = bz - 26; z <= bz + 26; z++) {
                    int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    for (int k = 2; k >= 0; k--) {
                        var bp = new net.minecraft.core.BlockPos(x, y + k, z);
                        if (l.getBlockState(bp).is(net.minecraft.tags.BlockTags.REPLACEABLE) && !l.getBlockState(bp).is(net.minecraft.world.level.block.Blocks.PINK_PETALS)) {
                            l.setBlock(bp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
            KatanasLendarias.LOGGER.info("KLTEST scenery {} score {} at {} {}", biome.location(), best, bx, bz);
            sp.teleportTo(l, bx + 0.5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz), bz + 0.5, 0, 0);
        });
    }

    private static void power(int i) {
        server(sp -> com.katanaslendarias.combat.ArmorPowers.use(sp, i));
    }

    private static void burst(int from, int step, int n, String name) {
        for (int i = 0; i < n; i++) {
            final int k = i;
            at(from + i * step, () -> shot("photo_" + name + "_" + k));
        }
    }

    private static void photos(int t) {
        at(t - 60, () -> {
            Minecraft.getInstance().getWindow().setWindowed(1920, 1080);
            cmd("gamerule sendCommandFeedback false");
            cmd("gamerule mobGriefing false");
            cmd("time set 2600");
            Minecraft.getInstance().options.fov().set(50);
        });
        at(t - 40, () -> scenery(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE));
        t += 420;
        at(t - 20, () -> {
            cmd("kill @e[type=!player]");
            cmd("item replace entity @s weapon.mainhand with katanaslendarias:lunar_katana");
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().gui.getChat().clearMessages(true);
            camera(CameraType.THIRD_PERSON_BACK);
            wear("shogun");
            cam(24, 3.4, 1.1, 1.25, 0);
        });
        burst(t + 30, 10, 2, "shogun_portrait");
        at(t + 52, () -> cam(-62, 3.6, 1.3, 1.1, 0));
        burst(t + 60, 10, 1, "sheathed_side");
        at(t + 70, () -> {
            cam(35, 4.2, 1.0, 1.1, 0);
            play(() -> KLAnimations.IAI);
        });
        burst(t + 74, 1, 9, "iai");
        at(t + 100, () -> cam(-28, 3.6, 1.2, 1.1, 0));
        burst(t + 172, 4, 16, "noto");
        t += 250;
        // every armour side by side
        at(t, () -> {
            String[] sets = {"tsubame", "kiri", "kame", "tengu", "shogun", "oni", "kitsune", "ryujin", "tsukuyomi"};
            server(sp -> {
                for (int i = 0; i < 9; i++) {
                    var a = new net.minecraft.world.entity.decoration.ArmorStand(net.minecraft.world.entity.EntityType.ARMOR_STAND, sp.level());
                    double x = sp.getX() + (4 - i) * 1.75, z = sp.getZ() + Math.abs(i - 4) * -0.35;
                    a.setPos(x, sp.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.util.Mth.floor(x), net.minecraft.util.Mth.floor(z)), z);
                    a.setYRot((i - 4) * -4);
                    a.setNoBasePlate(true);
                    a.setShowArms(true);
                    var set = com.katanaslendarias.armor.ArmorSet.valueOf(sets[i].toUpperCase(java.util.Locale.ROOT));
                    for (var ty : new net.minecraft.world.item.ArmorItem.Type[] {net.minecraft.world.item.ArmorItem.Type.HELMET, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, net.minecraft.world.item.ArmorItem.Type.BOOTS}) {
                        a.setItemSlot(ty.getSlot(), com.katanaslendarias.registry.KLArmor.piece(set, ty));
                    }
                    a.setRightArmPose(new net.minecraft.core.Rotations(-8, 0, 8));
                    a.setLeftArmPose(new net.minecraft.core.Rotations(-8, 0, -8));
                    sp.level().addFreshEntity(a);
                }
                sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY(), sp.getZ() - 14, 0, 0);
            });
        });
        at(t + 5, () -> {
            Minecraft mc = Minecraft.getInstance();
            var eye = mc.player.position();
            com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(new net.minecraft.world.phys.Vec3(eye.x, eye.y + 1.9, eye.z + 14 + 7.6), 180, 5, 0);
        });
        burst(t + 25, 10, 2, "armors_lineup");
        at(t + 46, () -> {
            cmd("kill @e[type=armor_stand]");
            cmd("tp @s ~ ~ ~14 0 0");
        });
        t += 60;
        Object[][] powers = {{"ryujin", 0, 200, 6.5, 2.2, 1.6}, {"tengu", 0, 160, 5.5, 1.6, 1.4}, {"tsubame", 0, 155, 5.0, 1.5, 1.4}, {"tengu", 0, 30, 6.0, 0.8, 1.5}, {"kitsune", 2, 20, 8.0, 2.2, 1.0}, {"tsukuyomi", 2, 25, 9.0, 4.0, 0.8}, {"kame", 0, 25, 5.0, 1.5, 1.0}, {"kitsune", 1, 28, 6.0, 1.6, 1.6}, {"shogun", 0, 150, 12.0, 3.0, 3.6},
            {"ryujin", 2, 160, 14.0, 2.5, 4.5}, {"tsukuyomi", 1, 30, 8.0, 3.4, 0.9}, {"oni", 0, 60, 13.0, 2.6, 2.0}, {"ryujin", 1, 70, 12.0, 2.4, 1.6}, {"shogun", 3, 150, 16.0, 4.0, 5.0}};
        for (Object[] p : powers) {
            final String set = (String) p[0];
            final int i = (Integer) p[1];
            at(t, () -> {
                cmd("kill @e[type=!player]");
                cmd("tp @s ~ ~ ~ 0 " + (set.equals("shogun") && i == 3 ? 18 : 4));
                wear(set);
                cam((Integer) p[2], (Double) p[3], (Double) p[4], (Double) p[5], 0);
            });
            at(t + 25, () -> power(i));
            burst(t + 31, 4, 11, set + i);
            at(t + 80, () -> Minecraft.getInstance().player.setDeltaMovement(0, 0, 0));
            t += 340;
        }
        at(t, () -> Minecraft.getInstance().stop());
    }

    private static int arenas;

    /** a clean grass platform in the open air */
    private static void arena() {
        if (arenas == 0) {
            arenas = 100000 + (int) (System.currentTimeMillis() / 1000 % 5000) * 16;
        }
        int x = arenas;
        server(sp -> {
            var l = sp.server.overworld();
            for (int cx = -2; cx <= 2; cx++) {
                for (int cz = -2; cz <= 3; cz++) {
                    l.getChunk((x >> 4) + cx, (x >> 4) + cz);
                }
            }
            for (int dx = -18; dx <= 18; dx++) {
                for (int dz = -18; dz <= 36; dz++) {
                    for (int y = 150; y < 156; y++) {
                        l.setBlock(new net.minecraft.core.BlockPos(x + dx, y, x + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                    for (int y = 144; y < 150; y++) {
                        l.setBlock(new net.minecraft.core.BlockPos(x + dx, y, x + dz), (y == 149 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.DIRT).defaultBlockState(), 2);
                    }
                }
            }
            sp.teleportTo(l, x + 0.5, 150, x + 0.5, 0, 8);
        });
    }

    /** scabbard, stances and every armour: -Psets=katana,tsubame,... */
    private static void samurai(int t, String[] sets) {
        int spot = 20000 + (int) (System.currentTimeMillis() / 1000 % 5000) * 40;
        at(t - 30, () -> cmd("execute in minecraft:overworld run spreadplayers " + spot + " " + spot + " 0 50 false @s"));
        at(t - 5, () -> {
            cmd("item replace entity @s weapon.mainhand with katanaslendarias:lunar_katana");
            cmd("clear @s minecraft:written_book");
            cmd("kill @e[type=!player]");
            cmd("time set 3000");
            cmd("gamerule sendCommandFeedback false");
            cmd("gamerule mobGriefing false");
            arena();
        });
        t += 160;
        for (String set : sets) {
            final int b = t;
            if (set.equals("veil")) {
                at(b, () -> {
                    arena();
                    wear("kiri");
                    cmd("time set 18000");
                    cmd("gamerule doMobLoot false");
                    cmd("difficulty hard");
                });
                at(b + 10, () -> {
                    for (String m : new String[] {"zombie ^ ^ ^8", "skeleton ^5 ^ ^9", "spider ^-5 ^ ^9", "piglin_brute ^3 ^ ^10 {IsImmuneToZombification:1b}", "vindicator ^-3 ^ ^10", "warden ^ ^ ^14", "creeper ^7 ^ ^7"}) {
                        cmd("summon " + m);
                    }
                    server(sp -> {
                        for (String c : new String[] {"com.vanguard.entity.midas.MidasBoss", "com.vanguard.entity.fallen.FallenMage"}) {
                            try {
                                for (var m : Class.forName(c).getMethods()) {
                                    if (m.getName().equals("spawn")) {
                                        m.invoke(null, sp.serverLevel(), sp.blockPosition().offset(0, 0, 9), 18, true);
                                    }
                                }
                            } catch (ReflectiveOperationException e) {
                                KatanasLendarias.LOGGER.error("KLTEST no boss {}", c, e);
                            }
                        }
                        sp.server.overworld().getEntitiesOfClass(net.minecraft.world.entity.monster.warden.Warden.class, sp.getBoundingBox().inflate(40)).forEach(w -> w.increaseAngerAt(sp, 120, false));
                    });
                });
                at(b + 130, () -> power(1));
                for (int k = 40; k < 330; k += 10) {
                    final int n = k;
                    at(b + k, () -> server(sp -> {
                        StringBuilder o = new StringBuilder();
                        for (var m : sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(60))) {
                            if (m.getTarget() == sp) {
                                o.append(m.getType().toShortString()).append(' ');
                            }
                        }
                        KatanasLendarias.LOGGER.info("KLTEST veil t{} hidden={} hp={} armor={} targets: {}", n, com.katanaslendarias.combat.Veil.hidden(sp), sp.getHealth(), sp.getArmorValue(), o);
                    }));
                }
                at(b + 160, () -> shot("veil_on"));
                t = b + 340;
                continue;
            }
            if (set.equals("biome")) {
                // the nearest Sakura Plains: go there and look around
                at(b, () -> {
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    cmd("time set 1000");
                    server(sp -> {
                        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, KatanasLendarias.id("sakura_plains"));
                        var found = sp.serverLevel().findClosestBiome3d(h -> h.is(key), sp.blockPosition(), 6400, 32, 64);
                        KatanasLendarias.LOGGER.info("KLTEST biome sakura_plains at {}", found == null ? "none" : found.getFirst() + " dist " + (int) Math.sqrt(found.getFirst().distSqr(sp.blockPosition())));
                        if (found != null) {
                            var p = found.getFirst();
                            sp.teleportTo(sp.serverLevel(), p.getX() + 0.5, 200, p.getZ() + 0.5, 0, 30);
                        }
                    });
                });
                at(b + 60, () -> server(sp -> {
                    int y = sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sp.getBlockX(), sp.getBlockZ());
                    sp.teleportTo(sp.serverLevel(), sp.getX(), y + 14, sp.getZ(), 0, 25);
                    KatanasLendarias.LOGGER.info("KLTEST biome here {}", sp.serverLevel().getBiome(sp.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("?"));
                }));
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(b + 140 + k * 30, () -> {
                        var p = Minecraft.getInstance().player;
                        double ang = n * Math.PI / 2;
                        net.minecraft.world.phys.Vec3 c = p.position(), eye = c.add(Math.cos(ang) * 40, 30, Math.sin(ang) * 40), d = c.subtract(eye);
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 160 + k * 30, () -> shot("biome_sakura_" + n));
                }
                at(b + 265, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 270;
                continue;
            }
            if (set.equals("heart")) {
                // only one Demon King: a second call is refused; once he falls, his heart calls him back
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    server(sp -> com.katanaslendarias.world.KLWorldData.of(sp.serverLevel()).shuten(com.katanaslendarias.world.KLWorldData.Shuten.SEALED));
                });
                java.util.function.Consumer<String> count = tag -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST heart {} shuten={} state={} hearts={}", tag,
                    sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(80), x -> x.kind == com.katanaslendarias.entity.BossKind.SHUTEN && x.isAlive()).size(),
                    com.katanaslendarias.world.KLWorldData.of(sp.serverLevel()).shuten(),
                    sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(80), i -> i.getItem().is(com.katanaslendarias.registry.KLItems.DEMON_HEART.get())).size()));
                at(b + 5, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(8, 0, 0), com.katanaslendarias.entity.BossKind.SHUTEN, false)));
                at(b + 110, () -> count.accept("first"));
                at(b + 112, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(-8, 0, 0), com.katanaslendarias.entity.BossKind.SHUTEN, false)));
                at(b + 220, () -> count.accept("second call"));
                at(b + 222, () -> cmd("kill @e[type=katanaslendarias:shuten]"));
                at(b + 320, () -> count.accept("after death"));
                at(b + 322, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(0, 0, 8), com.katanaslendarias.entity.BossKind.SHUTEN, false)));
                at(b + 430, () -> count.accept("revived"));
                t = b + 440;
                continue;
            }
            if (set.equals("lands")) {
                // a map of the biomes around the centre of the world (one pixel = 32 blocks), and where /locate finds each temple
                at(b, () -> server(sp -> {
                    var l = sp.serverLevel();
                    var src = l.getChunkSource().getGenerator().getBiomeSource();
                    var sampler = l.getChunkSource().randomState().sampler();
                    int r = 7680, step = 32, n = 2 * r / step;
                    var img = new java.awt.image.BufferedImage(n, n, java.awt.image.BufferedImage.TYPE_INT_RGB);
                    java.util.Map<String, Integer> count = new java.util.TreeMap<>();
                    long t0 = System.currentTimeMillis();
                    for (int i = 0; i < n; i++) {
                        for (int j = 0; j < n; j++) {
                            int x = -r + i * step, z = -r + j * step;
                            var h = src.getNoiseBiome(x >> 2, 16, z >> 2, sampler);
                            String id = h.unwrapKey().map(k -> k.location().toString()).orElse("?");
                            count.merge(id.startsWith("katanaslendarias") ? id : id.contains("ocean") ? "ocean" : "other", 1, Integer::sum);
                            int c = switch (id) {
                                case "katanaslendarias:sakura_plains" -> 0xFF9EC8;
                                case "katanaslendarias:eternal_snow" -> 0xF0F8FF;
                                case "katanaslendarias:shadow_bamboo" -> 0x6A3AA8;
                                case "katanaslendarias:dragon_forest" -> 0x2AC8A0;
                                case "katanaslendarias:volcanic_lands" -> 0xE0501A;
                                case "katanaslendarias:demon_land" -> 0x500010;
                                default -> id.contains("ocean") ? 0x1A3A8A : id.contains("river") ? 0x3A6AD8 : id.contains("snow") || id.contains("frozen") ? 0xA0B0B8
                                    : id.contains("desert") || id.contains("badlands") ? 0xA89A60 : 0x4A7A3A;
                            };
                            img.setRGB(i, j, c);
                        }
                    }
                    KatanasLendarias.LOGGER.info("KLTEST lands map {} ms counts {}", System.currentTimeMillis() - t0, count);
                    var g = img.createGraphics();
                    var reg = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    for (String v : new String[] {"sakura", "snow", "bamboo", "dragon", "volcano", "demon"}) {
                        for (String kind : new String[] {"_temple", "_small_temple"}) {
                            var holder = reg.getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, KatanasLendarias.id(v + kind)));
                            if (holder.isEmpty()) {
                                continue;
                            }
                            long t1 = System.currentTimeMillis();
                            var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, net.minecraft.core.HolderSet.direct(holder.get()),
                                net.minecraft.core.BlockPos.ZERO, kind.equals("_temple") ? 5 : 14, false);
                            KatanasLendarias.LOGGER.info("KLTEST lands {}{} at {} ({} ms)", v, kind, found == null ? "none" : found.getFirst().toShortString()
                                + " dist " + (int) Math.sqrt(found.getFirst().distSqr(net.minecraft.core.BlockPos.ZERO)), System.currentTimeMillis() - t1);
                            if (found != null) {
                                int px = (found.getFirst().getX() + r) / step, pz = (found.getFirst().getZ() + r) / step;
                                g.setColor(kind.equals("_temple") ? java.awt.Color.WHITE : java.awt.Color.BLACK);
                                int s = kind.equals("_temple") ? 9 : 5;
                                g.fillRect(px - s / 2, pz - s / 2, s, s);
                            }
                        }
                    }
                    g.setColor(java.awt.Color.YELLOW);
                    g.drawLine(n / 2 - 6, n / 2, n / 2 + 6, n / 2);
                    g.drawLine(n / 2, n / 2 - 6, n / 2, n / 2 + 6);
                    try {
                        java.io.File out = new java.io.File(Minecraft.getInstance().gameDirectory, "screenshots/kl_lands_map.png");
                        out.getParentFile().mkdirs();
                        javax.imageio.ImageIO.write(img, "png", out);
                    } catch (java.io.IOException e) {
                        KatanasLendarias.LOGGER.error("map", e);
                    }
                }));
                t = b + 40;
                continue;
            }
            if (set.equals("wanderer")) {
                // the four slots: learn scrolls (with the rules), use them with B, N, M and V; then every new technique on dummies
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect give @s minecraft:resistance infinite 4 true");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:hagane_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> server(sp -> {
                    net.minecraft.world.item.ItemStack k = sp.getMainHandItem();
                    StringBuilder log = new StringBuilder();
                    for (var t2 : new com.katanaslendarias.item.Technique[] {com.katanaslendarias.item.Technique.TSUBAME, com.katanaslendarias.item.Technique.INAZUMA,
                        com.katanaslendarias.item.Technique.HYAKUREN, com.katanaslendarias.item.Technique.RAIKO, com.katanaslendarias.item.Technique.BANJIN,
                        com.katanaslendarias.item.Technique.IAI, com.katanaslendarias.item.Technique.TSUBAME}) {
                        // through the real crafting recipe
                        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(k,
                            com.katanaslendarias.item.TechniqueScrollItem.of(com.katanaslendarias.registry.KLItems.TECHNIQUE_SCROLL.get(), t2)));
                        var r = sp.server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, sp.level());
                        if (r.isPresent()) {
                            k = r.get().value().assemble(input, sp.level().registryAccess());
                        }
                        var s = com.katanaslendarias.item.WandererKatanaItem.slots(k);
                        log.append(" ").append(t2.id).append(r.isPresent() ? ":ok" : ":refused").append("->[");
                        for (var q : s) {
                            log.append(q == null ? "-" : q.id).append(",");
                        }
                        log.append("]");
                    }
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, k);
                    com.katanaslendarias.combat.KLUltimates.setCharge(sp, 100);
                    KatanasLendarias.LOGGER.info("KLTEST wanderer learn{}", log);
                }));
                java.util.function.IntConsumer foes = at0 -> at(at0, () -> {
                    cmd("kill @e[type=!player,type=!item]");
                    for (String m : new String[] {"husk ^ ^ ^3", "husk ^2 ^ ^5", "husk ^-2 ^ ^5", "husk ^ ^ ^8", "husk ^3 ^ ^9", "husk ^-4 ^ ^7"}) {
                        cmd("summon " + m + " {NoAI:1b,PersistenceRequired:1b,Health:400f,attributes:[{id:\"minecraft:generic.max_health\",base:400}]}");
                    }
                });
                String[] keys = {"B", "N", "M", "V"};
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    int at0 = b + 20 + k * 70;
                    foes.accept(at0);
                    at(at0 + 6, () -> {
                        var km = n == 0 ? com.katanaslendarias.client.KLHud.POWER_A : n == 1 ? com.katanaslendarias.client.KLHud.POWER_B
                            : n == 2 ? com.katanaslendarias.client.KLHud.POWER_C : com.katanaslendarias.client.KLHud.ULTIMATE;
                        net.minecraft.client.KeyMapping.click(km.getKey());
                    });
                    for (int q = 0; q < 3; q++) {
                        final int m = q;
                        at(at0 + 14 + q * 12, () -> shot("wanderer_key" + keys[n] + "_" + m));
                    }
                    at(at0 + 60, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST wanderer key {} foes left hp {} cd={} charge={}", keys[n],
                        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(20), z -> z.isAlive()).stream()
                            .map(z -> (int) z.getHealth()).toList(), sp.getPersistentData().getLong("katanaslendarias_cd_" + (n == 2 ? 7 : n == 3 ? 8 : n + 1)) - sp.level().getGameTime(),
                        (int) com.katanaslendarias.combat.KLUltimates.charge(sp))));
                }
                // V again without charge: refused
                at(b + 300, () -> net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.ULTIMATE.getKey()));
                at(b + 304, () -> shot("wanderer_hud"));
                int w = b + 320;
                com.katanaslendarias.item.Technique[] all = {com.katanaslendarias.item.Technique.TSUBAME, com.katanaslendarias.item.Technique.KABUTO,
                    com.katanaslendarias.item.Technique.HANAFUBUKI, com.katanaslendarias.item.Technique.HYOUSEN, com.katanaslendarias.item.Technique.INAZUMA,
                    com.katanaslendarias.item.Technique.BUNSHIN, com.katanaslendarias.item.Technique.HYAKUREN, com.katanaslendarias.item.Technique.TSUKINOWA,
                    com.katanaslendarias.item.Technique.BANJIN, com.katanaslendarias.item.Technique.RYUJIN};
                for (int k = 0; k < all.length; k++) {
                    final var tech = all[k];
                    int at0 = w + k * 80;
                    foes.accept(at0);
                    at(at0 + 2, () -> server(sp -> sp.teleportTo(sp.serverLevel(), arenas + 0.5, 150, arenas + 0.5, 0, 8)));
                    at(at0 + 8, () -> server(sp -> com.katanaslendarias.combat.WandererArts.debugRun(sp, tech)));
                    for (int q = 0; q < 3; q++) {
                        final int m = q;
                        at(at0 + 16 + q * 14, () -> shot("wanderer_" + tech.id + "_" + m));
                    }
                    at(at0 + 74, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST wanderer tech {} foes hp {}", tech.id,
                        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(24), z -> z.isAlive()).stream()
                            .map(z -> (int) z.getHealth()).toList())));
                }
                t = w + all.length * 80 + 10;
                continue;
            }
            if (set.equals("sharpen")) {
                // the five sharpeners, from 10 damage to 50, with the wrong ones refusing
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:hagane_katana");
                    cmd("clear @s minecraft:flint");
                    cmd("give @s minecraft:flint 5");
                    cmd("give @s minecraft:iron_ingot 5");
                    cmd("give @s katanaslendarias:tamahagane_ingot 5");
                    cmd("give @s minecraft:diamond 5");
                    cmd("give @s katanaslendarias:hihiirokane_ingot 5");
                    camera(CameraType.FIRST_PERSON);
                });
                net.minecraft.world.level.block.Block[] blocks = {com.katanaslendarias.registry.KLBlocks.STONE_SHARPENER.get(), com.katanaslendarias.registry.KLBlocks.IRON_SHARPENER.get(),
                    com.katanaslendarias.registry.KLBlocks.TAMAHAGANE_SHARPENER.get(), com.katanaslendarias.registry.KLBlocks.DIAMOND_SHARPENER.get(),
                    com.katanaslendarias.registry.KLBlocks.HIHIIROKANE_SHARPENER.get()};
                at(b + 6, () -> server(sp -> {
                    var l = sp.serverLevel();
                    for (int i = 0; i < 5; i++) {
                        l.setBlock(sp.blockPosition().offset(-4 + i * 2, 0, 3), blocks[i].defaultBlockState(), 3);
                    }
                }));
                at(b + 12, () -> shot("sharpeners"));
                at(b + 14, () -> server(sp -> {
                    var l = sp.serverLevel();
                    StringBuilder log = new StringBuilder();
                    java.util.function.IntFunction<Integer> use = i -> {
                        var pos = sp.blockPosition().offset(-4 + i * 2, 0, 3);
                        sp.getCooldowns().removeCooldown(sp.getMainHandItem().getItem());
                        l.getBlockState(pos).useItemOn(sp.getMainHandItem(), l, sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
                        return com.katanaslendarias.item.WandererKatanaItem.sharpness(sp.getMainHandItem());
                    };
                    log.append(" wrong(iron at 0)=").append(use.apply(1));
                    for (int lv = 0; lv < 25; lv++) {
                        log.append(" ").append(use.apply(lv / 5));
                    }
                    log.append(" extra=").append(use.apply(4));
                    var mods = sp.getMainHandItem().get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
                    double dmg = 1;
                    for (var e : mods.modifiers()) {
                        if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) {
                            dmg += e.modifier().amount();
                        }
                    }
                    int left = 0;
                    for (var it : sp.getInventory().items) {
                        left += it.is(net.minecraft.world.item.Items.FLINT) || it.is(net.minecraft.world.item.Items.IRON_INGOT) || it.is(net.minecraft.world.item.Items.DIAMOND)
                            || it.is(com.katanaslendarias.registry.KLItems.TAMAHAGANE_INGOT.get()) || it.is(com.katanaslendarias.registry.KLItems.HIHIIROKANE_INGOT.get()) ? it.getCount() : 0;
                    }
                    KatanasLendarias.LOGGER.info("KLTEST sharpen{} damage={} materialsLeft={}", log, dmg, left);
                }));
                at(b + 20, () -> {
                    var p = Minecraft.getInstance().player;
                    var eye = p.position().add(4, 3.5, -1);
                    var c = p.position().add(0, 0.4, 3);
                    var d = c.subtract(eye);
                    float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                    com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                });
                at(b + 26, () -> shot("sharpeners_side"));
                at(b + 30, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 40;
                continue;
            }
            if (set.equals("tiers")) {
                // a lord falls, leaves his seal; broken on the ground, the seal calls him back one level stronger
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect clear @s minecraft:resistance");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                });
                at(b + 6, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(0, 0, 10), com.katanaslendarias.entity.BossKind.HANZO, false)));
                java.util.function.Consumer<String> probe = tag -> server(sp -> {
                    var l = sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(60));
                    if (l.isEmpty()) {
                        KatanasLendarias.LOGGER.info("KLTEST tiers {} no boss", tag);
                        return;
                    }
                    var boss = l.get(0);
                    boss.invulnerableTime = 0;
                    float before = boss.getHealth();
                    boss.hurt(sp.damageSources().playerAttack(sp), 40);
                    float taken = before - boss.getHealth();
                    sp.setHealth(sp.getMaxHealth());
                    sp.invulnerableTime = 0;
                    float hp = sp.getHealth();
                    sp.hurt(sp.damageSources().mobAttack(boss), 6);
                    float hit = hp - sp.getHealth();
                    sp.setHealth(sp.getMaxHealth());
                    KatanasLendarias.LOGGER.info("KLTEST tiers {} boss={} tier={} took {} of 40, dealt {} of 6, falls={}", tag, boss.kind.id, com.katanaslendarias.entity.BossTiers.tier(boss),
                        taken, hit, com.katanaslendarias.world.KLWorldData.of(sp.serverLevel()).defeats(boss.kind.id));
                });
                at(b + 200, () -> probe.accept("first"));
                at(b + 210, () -> server(sp -> sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(60)).forEach(x -> x.kill())));
                at(b + 260, () -> server(sp -> {
                    var seals = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(60),
                        i -> i.getItem().is(com.katanaslendarias.registry.KLItems.BOSS_SEAL.get()));
                    KatanasLendarias.LOGGER.info("KLTEST tiers seals dropped: {}", seals.stream().map(i -> i.getItem().getHoverName().getString()).toList());
                    KatanasLendarias.LOGGER.info("KLTEST tiers ground {} bag seals {}", sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        sp.getBoundingBox().inflate(60)).stream().map(i -> i.getItem().getHoverName().getString() + "@" + (int) i.distanceTo(sp)).toList(),
                        sp.getInventory().items.stream().filter(i -> i.is(com.katanaslendarias.registry.KLItems.BOSS_SEAL.get())).count());
                    if (seals.isEmpty()) {
                        var bag = sp.getInventory().items.stream().filter(i -> i.is(com.katanaslendarias.registry.KLItems.BOSS_SEAL.get())).findFirst();
                        if (bag.isPresent()) {
                            seals = java.util.List.of(new net.minecraft.world.entity.item.ItemEntity(sp.level(), sp.getX(), sp.getY(), sp.getZ(), bag.get().copy()));
                            bag.get().setCount(0);
                        }
                    }
                    if (seals.isEmpty()) {
                        return;
                    }
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, seals.get(0).getItem().copy());
                    seals.forEach(net.minecraft.world.entity.Entity::discard);
                    var ground = sp.blockPosition().offset(0, -1, 10);
                    var res = sp.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground).add(0, 0.5, 0), net.minecraft.core.Direction.UP, ground, false)));
                    KatanasLendarias.LOGGER.info("KLTEST tiers seal used: {} left {}", res, sp.getMainHandItem().getCount());
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.SAKURA_KATANA.get()));
                }));
                at(b + 420, () -> probe.accept("revived"));
                at(b + 402, () -> shot("tiers_revived"));
                at(b + 430, () -> server(sp -> sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(60)).forEach(x -> x.kill())));
                at(b + 560, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST tiers second fall drops: {}", sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    sp.getBoundingBox().inflate(60)).stream().map(i -> i.getItem().getCount() + " " + i.getItem().getHoverName().getString()).toList())));
                t = b + 580;
                continue;
            }
            if (set.equals("tenmac")) {
                // the third power of the four-star katana, from its key (M)
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect give @s minecraft:resistance infinite 4 true");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:tenma_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> {
                    for (String m : new String[] {"husk ^ ^ ^9", "husk ^3 ^ ^11", "husk ^-3 ^ ^11", "husk ^5 ^ ^14", "husk ^-5 ^ ^7"}) {
                        cmd("summon " + m + " {NoAI:1b,PersistenceRequired:1b,Health:400f,attributes:[{id:\"minecraft:generic.max_health\",base:400}]}");
                    }
                });
                at(b + 12, () -> shot("tenmac_hud"));
                at(b + 14, () -> net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.POWER_C.getKey()));
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(b + 30 + k * 16, () -> shot("tenmac_" + n));
                }
                at(b + 100, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST tenmac foes {}", sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class,
                    sp.getBoundingBox().inflate(30), z -> z.isAlive()).stream().map(z -> (int) z.getHealth() + "@" + (int) z.distanceTo(sp)).toList())));
                at(b + 102, () -> net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.POWER_C.getKey()));
                at(b + 106, () -> shot("tenmac_cooldown"));
                t = b + 120;
                continue;
            }
            if (set.equals("parry")) {
                // the guard pressed just in time turns a blow aside and answers; pressed too early it does nothing
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect clear @s minecraft:resistance");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> cmd("summon vindicator ^ ^ ^2.5 {NoAI:1b,PersistenceRequired:1b,Health:200f,attributes:[{id:\"minecraft:generic.max_health\",base:200}],CustomName:'\"alvo\"'}"));
                java.util.function.Consumer<String> blow = tag -> server(sp -> {
                    var foe = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(12)).stream().findFirst().orElse(null);
                    if (foe == null) {
                        KatanasLendarias.LOGGER.info("KLTEST parry {} no foe", tag);
                        return;
                    }
                    sp.setHealth(sp.getMaxHealth());
                    sp.invulnerableTime = 0;
                    float hp = sp.getHealth(), fhp = foe.getHealth();
                    sp.hurt(sp.damageSources().mobAttack(foe), 8);
                    com.katanaslendarias.combat.KLPowers.later(sp.serverLevel(), 8, () -> KatanasLendarias.LOGGER.info("KLTEST parry {} player took {} foe {} -> {} caught={}", tag,
                        hp - sp.getHealth(), fhp, foe.getHealth(), com.katanaslendarias.combat.Juggle.trapped(foe)));
                });
                at(b + 20, com.katanaslendarias.client.ParryClient::press);
                at(b + 23, () -> blow.accept("on-time"));
                for (int k = 0; k < 3; k++) {
                    final int n = k;
                    at(b + 25 + k * 3, () -> shot("parry_" + n));
                }
                at(b + 60, com.katanaslendarias.client.ParryClient::press);
                at(b + 72, () -> blow.accept("late"));
                at(b + 100, () -> blow.accept("none"));
                at(b + 130, () -> {
                    cmd("kill @e[type=!player]");
                    server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(0, 0, 3), com.katanaslendarias.entity.BossKind.AKAONI, false));
                });
                at(b + 260, com.katanaslendarias.client.ParryClient::press);
                at(b + 262, () -> blow.accept("boss"));
                at(b + 266, () -> shot("parry_boss"));
                t = b + 290;
                continue;
            }
            if (set.equals("skills")) {
                // the skill tree: levels from a fight, steps learned, their effects, the screen, a shorter dash
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                });
                at(b + 4, () -> server(sp -> {
                    var d = com.katanaslendarias.skill.SamuraiSkills.data(sp);
                    d.putInt("level", 0);
                    d.putInt("xp", 0);
                    for (var n : com.katanaslendarias.skill.SamuraiSkills.Node.values()) {
                        d.remove(n.id());
                    }
                    sp.setData(com.katanaslendarias.skill.SamuraiSkills.DATA, d);
                    com.katanaslendarias.skill.SamuraiSkills.apply(sp);
                    KatanasLendarias.LOGGER.info("KLTEST skills before dmg={} hp={} speed={}", sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE),
                        sp.getMaxHealth(), sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
                }));
                at(b + 6, () -> cmd("summon zombie ^ ^ ^3 {NoAI:1b,Health:4f}"));
                at(b + 10, () -> server(sp -> {
                    var z = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
                    if (z != null) {
                        z.hurt(sp.damageSources().playerAttack(sp), 50);
                    }
                }));
                at(b + 16, () -> server(sp -> {
                    var d = com.katanaslendarias.skill.SamuraiSkills.data(sp);
                    KatanasLendarias.LOGGER.info("KLTEST skills after kill level={} xp={}", d.getInt("level"), d.getInt("xp"));
                    com.katanaslendarias.skill.SamuraiSkills.grantLevels(sp, 12);
                    for (var n : new com.katanaslendarias.skill.SamuraiSkills.Node[] {com.katanaslendarias.skill.SamuraiSkills.Node.SWORD_1,
                        com.katanaslendarias.skill.SamuraiSkills.Node.SWORD_3, com.katanaslendarias.skill.SamuraiSkills.Node.SWORD_2,
                        com.katanaslendarias.skill.SamuraiSkills.Node.SWORD_3, com.katanaslendarias.skill.SamuraiSkills.Node.GUARD_1,
                        com.katanaslendarias.skill.SamuraiSkills.Node.GUARD_2, com.katanaslendarias.skill.SamuraiSkills.Node.SPEED_1,
                        com.katanaslendarias.skill.SamuraiSkills.Node.SPEED_2, com.katanaslendarias.skill.SamuraiSkills.Node.SPEED_3,
                        com.katanaslendarias.skill.SamuraiSkills.Node.SPIRIT_1}) {
                        com.katanaslendarias.skill.SamuraiSkills.learn(sp, n.ordinal());
                    }
                    KatanasLendarias.LOGGER.info("KLTEST skills learned dmg={} hp={} armor={} speed={} points={}",
                        sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), sp.getMaxHealth(),
                        sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR),
                        sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED),
                        com.katanaslendarias.skill.SamuraiSkills.points(com.katanaslendarias.skill.SamuraiSkills.data(sp)));
                }));
                at(b + 24, () -> net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.DASH.getKey()));
                at(b + 30, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST skills dash cooldown left={}",
                    sp.getPersistentData().getLong("katanaslendarias_cd_0") - sp.level().getGameTime())));
                at(b + 34, com.katanaslendarias.client.SkillClient::open);
                at(b + 44, () -> shot("skills_screen"));
                at(b + 46, () -> Minecraft.getInstance().setScreen(null));
                t = b + 60;
                continue;
            }
            if (set.equals("weather")) {
                // a lord's fight: rain with petals, lightning; his fall: the world slows down
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 6, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(0, 0, 12), com.katanaslendarias.entity.BossKind.HANZO, false)));
                at(b + 200, () -> shot("weather_fight"));
                at(b + 204, () -> KatanasLendarias.LOGGER.info("KLTEST weather strength={}", com.katanaslendarias.client.BattleWeatherClient.strength()));
                at(b + 210, () -> server(sp -> sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(60)).forEach(x -> x.kill())));
                at(b + 214, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST weather tickrate after blow={}", sp.server.tickRateManager().tickrate())));
                at(b + 216, () -> shot("weather_final"));
                at(b + 300, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST weather tickrate later={}", sp.server.tickRateManager().tickrate())));
                t = b + 320;
                continue;
            }
            if (set.startsWith("clothes_")) {
                String color = set.substring(8);
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("item replace entity @s armor.head with katanaslendarias:" + color + "_hachimaki");
                    cmd("item replace entity @s armor.chest with katanaslendarias:" + color + "_kimono");
                    cmd("item replace entity @s armor.legs with katanaslendarias:" + color + "_hakama");
                    cmd("item replace entity @s armor.feet with katanaslendarias:" + color + "_zori");
                    camera(CameraType.THIRD_PERSON_FRONT);
                });
                at(b + 14, () -> shot("clothes_" + color + "_front"));
                at(b + 15, () -> camera(CameraType.THIRD_PERSON_BACK));
                at(b + 22, () -> shot("clothes_" + color + "_back"));
                at(b + 24, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST clothes {} armor={}", color, sp.getArmorValue())));
                t = b + 30;
                continue;
            }
            if (set.equals("village")) {
                // the nearest village: built, its people, and the smith sharpening a Wanderer's Katana
                final net.minecraft.core.BlockPos[] where = new net.minecraft.core.BlockPos[1];
                at(b, () -> {
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    cmd("time set 1000");
                    server(sp -> {
                        var l = sp.serverLevel();
                        var reg = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                        var holder = reg.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, KatanasLendarias.id("japanese_village")));
                        var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, net.minecraft.core.HolderSet.direct(holder), sp.blockPosition(), 60, false);
                        KatanasLendarias.LOGGER.info("KLTEST village at {}", found == null ? "none" : found.getFirst() + " dist " + (int) Math.sqrt(found.getFirst().distSqr(sp.blockPosition())));
                        if (found == null) {
                            return;
                        }
                        where[0] = found.getFirst();
                        for (int cx = (where[0].getX() - 48) >> 4; cx <= (where[0].getX() + 48) >> 4; cx++) {
                            for (int cz = (where[0].getZ() - 48) >> 4; cz <= (where[0].getZ() + 48) >> 4; cz++) {
                                l.getChunk(cx, cz);
                            }
                        }
                        int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, where[0].getX(), where[0].getZ());
                        where[0] = new net.minecraft.core.BlockPos(where[0].getX(), y, where[0].getZ());
                        sp.teleportTo(l, where[0].getX() + 0.5, y + 40, where[0].getZ() + 0.5, 0, 90);
                    });
                });
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(b + 200 + k * 30, () -> {
                        if (where[0] == null) {
                            return;
                        }
                        double ang = n * Math.PI / 2 + 0.6;
                        net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(where[0]), eye = n == 3 ? c.add(1, 70, 1) : c.add(Math.cos(ang) * 50, 28, Math.sin(ang) * 50), d = c.subtract(eye);
                        server(sp -> sp.teleportTo(sp.serverLevel(), eye.x, eye.y, eye.z, 0, 0));
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 225 + k * 30, () -> shot("village_" + n));
                }
                at(b + 330, () -> {
                    com.katanaslendarias.client.fx.CineCamera.photo = null;
                    if (where[0] == null) {
                        return;
                    }
                    server(sp -> {
                        var l = sp.serverLevel();
                        var box = new net.minecraft.world.phys.AABB(where[0]).inflate(48);
                        var smiths = l.getEntitiesOfClass(com.katanaslendarias.entity.SmithEntity.class, box);
                        var villagers = l.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box);
                        KatanasLendarias.LOGGER.info("KLTEST village smiths={} villagers={} types={} offers={}", smiths.size(), villagers.size(),
                            villagers.stream().map(v -> net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.getKey(v.getVillagerData().getType()).toString()).distinct().toList(),
                            smiths.isEmpty() ? 0 : smiths.get(0).getOffers().size());
                        if (!smiths.isEmpty()) {
                            var smith = smiths.get(0);
                            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                            sp.teleportTo(l, smith.getX() + 1.5, smith.getY(), smith.getZ(), 90, 0);
                            var katana = new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.HAGANE_KATANA.get());
                            sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, katana);
                            sp.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 20));
                            boolean a = smith.sharpen(sp, sp.getMainHandItem()), c = smith.sharpen(sp, sp.getMainHandItem());
                            KatanasLendarias.LOGGER.info("KLTEST village smith sharpened {} {} -> level {}", a, c, com.katanaslendarias.item.WandererKatanaItem.sharpness(sp.getMainHandItem()));
                        }
                    });
                });
                at(b + 336, () -> shot("village_smith"));
                t = b + 350;
                continue;
            }
            if (set.equals("jvillager")) {
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    camera(CameraType.FIRST_PERSON);
                });
                at(b + 4, () -> {
                    cmd("summon villager ^ ^ ^3 {NoAI:1b,Rotation:[180f,0f],VillagerData:{type:\"katanaslendarias:japanese\",profession:\"minecraft:weaponsmith\",level:2}}");
                    cmd("summon villager ^1.5 ^ ^3 {NoAI:1b,Rotation:[180f,0f],VillagerData:{type:\"katanaslendarias:japanese\",profession:\"minecraft:none\",level:1}}");
                    cmd("summon katanaslendarias:smith ^-1.5 ^ ^3 {NoAI:1b,Rotation:[180f,0f]}");
                });
                at(b + 16, () -> shot("jvillager"));
                t = b + 24;
                continue;
            }
            if (set.startsWith("launchhit_")) {
                // the launcher only lifts what it really hits: one dummy in front, one beside the samurai, one a little too far
                String kat = set.substring(10);
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect give @s minecraft:resistance infinite 4 true");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + kat + "_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> {
                    String hp = " {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}],CustomName:'\"%s\"'}";
                    cmd("summon husk ^ ^ ^2.4" + String.format(hp, "front"));
                    cmd("summon husk ^3.2 ^ ^0.2" + String.format(hp, "beside"));
                    cmd("summon husk ^0.6 ^ ^4.9" + String.format(hp, "far"));
                });
                // the first click only draws the katana from its scabbard
                at(b + 8, () -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey()));
                at(b + 18, () -> Minecraft.getInstance().options.keyDown.setDown(true));
                for (int k = 0; k < 3; k++) {
                    at(b + 20 + k * 14, () -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey()));
                }
                at(b + 20 + 2 * 14 + 8, () -> Minecraft.getInstance().options.keyDown.setDown(false));
                for (int k = 0; k < 3; k++) {
                    final int n = k;
                    at(b + 20 + 2 * 14 + 10 + k * 6, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST launchhit {} t{} {}", kat, n,
                        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(10)).stream()
                            .map(m -> m.getCustomName().getString() + " dy=" + String.format("%.1f", m.getY() - sp.blockPosition().getY()) + " caught="
                                + com.katanaslendarias.combat.Juggle.trapped(m) + " hp=" + (int) m.getHealth()).toList())));
                    at(b + 20 + 2 * 14 + 12 + k * 6, () -> shot("launchhit_" + kat + "_" + n));
                }
                t = b + 100;
                continue;
            }
            if (set.startsWith("inside_")) {
                // inside a great temple: the stairway to the gate, the stairs between the floors, the floor before the lord and his hall
                String kind = set.substring(7);
                final net.minecraft.world.level.levelgen.structure.StructureStart[] st = new net.minecraft.world.level.levelgen.structure.StructureStart[1];
                at(b, () -> {
                    cmd("kill @e[type=!player]");
                    cmd("time set 1000");
                    cmd("gamemode spectator");
                });
                at(b + 20, () -> server(sp -> {
                    var l = sp.serverLevel();
                    var reg = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                    var holder = reg.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, KatanasLendarias.id(kind + "_temple")));
                    var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, net.minecraft.core.HolderSet.direct(holder), sp.blockPosition(), 8, false);
                    if (found == null) {
                        KatanasLendarias.LOGGER.info("KLTEST inside {} none", kind);
                        return;
                    }
                    var p = found.getFirst();
                    for (int cx = (p.getX() - 140) >> 4; cx <= (p.getX() + 140) >> 4; cx++) {
                        for (int cz = (p.getZ() - 140) >> 4; cz <= (p.getZ() + 140) >> 4; cz++) {
                            l.getChunk(cx, cz);
                        }
                    }
                    var starts = l.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(p), s -> s == holder.value());
                    st[0] = starts.isEmpty() ? null : starts.get(0);
                    KatanasLendarias.LOGGER.info("KLTEST inside {} at {} start={} gate={} face={}", kind, p, st[0] != null,
                        st[0] == null ? "-" : com.katanaslendarias.world.TempleStructure.local(st[0], 0, 0, -76).toShortString(),
                        st[0] == null ? "-" : com.katanaslendarias.world.TempleStructure.facing(st[0]));
                }));
                // eye and target, in the temple's own coordinates
                int[][] views = {{0, 34, -190, 0, 0, -100}, {26, 30, -150, 0, 2, -80}, {13, 4, 24, 20, 5, 36}, {-14, 13, 25, -20, 13, 36},
                    {-18, 23, 22, 18, 20, 63}, {-20, 40, 21, 0, 29, 48}, {0, 30, 20, 0, 30, 48}};
                String[] names = {"stairway", "gate", "stairs1", "stairs2", "penultimate", "boss_hall", "boss_altar"};
                for (int k = 0; k < views.length; k++) {
                    final int[] v = views[k];
                    final String name = names[k];
                    at(b + 80 + k * 50, () -> {
                        if (st[0] == null) {
                            return;
                        }
                        var eyeP = com.katanaslendarias.world.TempleStructure.local(st[0], v[0], v[1], v[2]);
                        var lookP = com.katanaslendarias.world.TempleStructure.local(st[0], v[3], v[4], v[5]);
                        net.minecraft.world.phys.Vec3 eye = net.minecraft.world.phys.Vec3.atCenterOf(eyeP), d = net.minecraft.world.phys.Vec3.atCenterOf(lookP).subtract(eye);
                        server(sp -> sp.teleportTo(sp.serverLevel(), eye.x, eye.y, eye.z, 0, 0));
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 80 + k * 50 + 40, () -> shot("inside_" + kind + "_" + name));
                }
                at(b + 80 + views.length * 50, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 90 + views.length * 50;
                continue;
            }
            if (set.startsWith("find_") || set.startsWith("findmini_")) {
                // the nearest real temple, as /locate finds it: fly there, look from the air, then walk the floors of the pagoda
                boolean mini = set.startsWith("findmini_");
                String kind = set.substring(mini ? 9 : 5);
                String struct = kind + (mini ? "_small_temple" : "_temple");
                int span = mini ? 30 : 130;
                final net.minecraft.core.BlockPos[] where = new net.minecraft.core.BlockPos[1];
                at(b, () -> {
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    cmd("time set 1000");
                    server(sp -> {
                        var l = sp.serverLevel();
                        var reg = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                        var holder = reg.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, KatanasLendarias.id(struct)));
                        var found = l.getChunkSource().getGenerator().findNearestMapStructure(l, net.minecraft.core.HolderSet.direct(holder), sp.blockPosition(), mini ? 60 : 8, false);
                        KatanasLendarias.LOGGER.info("KLTEST find {} at {}", struct, found == null ? "none" : found.getFirst() + " dist " + (int) Math.sqrt(found.getFirst().distSqr(sp.blockPosition())));
                        if (found != null) {
                            where[0] = found.getFirst();
                            // every chunk of it, made now
                            for (int cx = (where[0].getX() - span) >> 4; cx <= (where[0].getX() + span) >> 4; cx++) {
                                for (int cz = (where[0].getZ() - span) >> 4; cz <= (where[0].getZ() + span) >> 4; cz++) {
                                    l.getChunk(cx, cz);
                                }
                            }
                            sp.teleportTo(l, where[0].getX() + 0.5, 260, where[0].getZ() + 0.5, 0, 90);
                        }
                    });
                });
                for (int k = 0; k < 5; k++) {
                    final int n = k;
                    at(b + 520 + k * 20, () -> {
                        if (where[0] == null) {
                            return;
                        }
                        server(sp -> {
                            var l = sp.serverLevel();
                            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, where[0].getX(), where[0].getZ());
                            where[0] = new net.minecraft.core.BlockPos(where[0].getX(), y, where[0].getZ());
                        });
                        double ang = n * Math.PI / 2 + 0.5;
                        net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(where[0]), eye = n == 4 ? c.add(1, mini ? 60 : 170, 1) : c.add(Math.cos(ang) * (mini ? 45 : 140), mini ? 25 : 70, Math.sin(ang) * (mini ? 45 : 140)), d = c.subtract(eye);
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 534 + k * 20, () -> shot((mini ? "findmini_" : "find_") + kind + "_" + n));
                }
                at(b + 640, () -> {
                    com.katanaslendarias.client.fx.CineCamera.photo = null;
                    if (where[0] == null) {
                        return;
                    }
                    server(sp -> {
                        var l = sp.serverLevel();
                        int altars = 0, chests = 0, spawners = 0, stairs = 0;
                        for (var bp : net.minecraft.core.BlockPos.betweenClosed(where[0].offset(-span, -30, -span), where[0].offset(span, 70, span))) {
                            var st = l.getBlockState(bp);
                            altars += st.is(com.katanaslendarias.world.SealedAltarBlock.ALTAR.get()) ? 1 : 0;
                            chests += st.is(net.minecraft.world.level.block.Blocks.CHEST) ? 1 : 0;
                            spawners += st.is(net.minecraft.world.level.block.Blocks.SPAWNER) ? 1 : 0;
                            stairs += st.getBlock() instanceof net.minecraft.world.level.block.StairBlock ? 1 : 0;
                        }
                        KatanasLendarias.LOGGER.info("KLTEST find {} guardians: {}", struct, l.getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class,
                            new net.minecraft.world.phys.AABB(where[0]).inflate(span)).stream().map(x -> x.kind.name()).toList());
                        KatanasLendarias.LOGGER.info("KLTEST find {} built: minions={} altars={} chests={} spawners={} stairs={}", struct,
                            l.getEntitiesOfClass(com.katanaslendarias.entity.TempleMinion.class, new net.minecraft.world.phys.AABB(where[0]).inflate(span)).size(), altars, chests, spawners, stairs);
                    });
                });
                t = b + 650;
                continue;
            }
            if (set.startsWith("temple_")) {
                // one temple on the arena, seen from four corners and from above; then count what lives in it
                String kind = set.substring(7);
                at(b, () -> {
                    arenas = 100000 + (int) (System.nanoTime() / 1000 % 9000) * 16;
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("effect give @s minecraft:resistance infinite 4 true");
                    cmd("gamemode creative");
                });
                at(b + 4, () -> cmd("place feature katanaslendarias:" + kind + "_temple ~ ~ ~"));
                for (int k = 0; k < 5; k++) {
                    final int n = k;
                    at(b + 12 + k * 8, () -> {
                        var p = Minecraft.getInstance().player;
                        double ang = n * Math.PI / 2 + 0.7;
                        net.minecraft.world.phys.Vec3 c = p.position().add(0, 3, 0), eye = n == 4 ? c.add(1, 34, 1) : c.add(Math.cos(ang) * 30, 13, Math.sin(ang) * 30), d = c.subtract(eye);
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 17 + k * 8, () -> shot("temple_" + kind + "_" + n));
                }
                at(b + 56, () -> {
                    com.katanaslendarias.client.fx.CineCamera.photo = null;
                    server(sp -> {
                        var box = sp.getBoundingBox().inflate(24, 12, 24);
                        var l = sp.serverLevel();
                        int altars = 0, chests = 0, spawners = 0;
                        for (var bp : net.minecraft.core.BlockPos.betweenClosed(sp.blockPosition().offset(-20, -4, -20), sp.blockPosition().offset(20, 12, 20))) {
                            var st = l.getBlockState(bp);
                            altars += st.is(com.katanaslendarias.world.SealedAltarBlock.ALTAR.get()) ? 1 : 0;
                            chests += st.is(net.minecraft.world.level.block.Blocks.CHEST) ? 1 : 0;
                            spawners += st.is(net.minecraft.world.level.block.Blocks.SPAWNER) ? 1 : 0;
                        }
                        KatanasLendarias.LOGGER.info("KLTEST temple {} minions={} altars={} chests={} spawners={}", kind,
                            l.getEntitiesOfClass(com.katanaslendarias.entity.TempleMinion.class, box).size(), altars, chests, spawners);
                    });
                });
                t = b + 62;
                continue;
            }
            if (set.startsWith("lord_")) {
                // a boss from the ritual to its death, blows on both sides; logs phases, damage taken and drops
                com.katanaslendarias.entity.BossKind kind = com.katanaslendarias.entity.BossKind.byId(set.substring(5));
                at(b - 10, () -> {
                    if (Minecraft.getInstance().player.isDeadOrDying()) {
                        Minecraft.getInstance().player.respawn();
                    }
                });
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect clear @s minecraft:resistance");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                    for (String q : new String[] {"head", "chest", "legs", "feet"}) {
                        cmd("item replace entity @s armor." + q + " with minecraft:netherite_" + (q.equals("head") ? "helmet" : q.equals("chest") ? "chestplate" : q.equals("legs") ? "leggings" : "boots") + "[enchantments={levels:{protection:4}}]");
                    }
                });
                at(b + 6, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(10)), kind, false)));
                at(b + 8, () -> {
                    var p = Minecraft.getInstance().player;
                    net.minecraft.world.phys.Vec3 f = p.getLookAngle().multiply(1, 0, 1).normalize(), side = new net.minecraft.world.phys.Vec3(-f.z, 0, f.x);
                    net.minecraft.world.phys.Vec3 eye = p.position().add(f.scale(5)).add(side.scale(17)).add(0, 6, 0), look = p.position().add(f.scale(5)).add(0, 2.5, 0), d = look.subtract(eye);
                    float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                    com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                });
                int checks = kind.boss ? 70 : 24;
                for (int k = 0; k < checks; k++) {
                    final int n = k;
                    at(b + 120 + k * 15, () -> server(sp -> {
                        if (sp.isDeadOrDying()) {
                            KatanasLendarias.LOGGER.info("KLTEST lord {} t{} PLAYER DIED", kind, n);
                            Minecraft.getInstance().execute(() -> Minecraft.getInstance().player.respawn());
                            return;
                        }
                        var l = sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(80));
                        if (l.isEmpty()) {
                            var drops = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(80)).stream().map(i -> i.getItem().getCount() + " " + i.getItem().getHoverName().getString()).toList();
                            KatanasLendarias.LOGGER.info("KLTEST lord {} gone t{} drops: {}", kind, n, drops);
                            return;
                        }
                        var boss = l.get(0);
                        sp.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, boss.getEyePosition());
                        if (n > 3) {
                            boss.invulnerableTime = 0;
                            boss.hurt(sp.damageSources().playerAttack(sp), 140);
                        }
                        KatanasLendarias.LOGGER.info("KLTEST lord {} t{} hp={} playerHp={} minions={} dist={}", kind, n, (int) boss.getHealth(), sp.getHealth(),
                            sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleMinion.class, sp.getBoundingBox().inflate(30)).size(), (int) boss.distanceTo(sp));
                        sp.setHealth(sp.getMaxHealth());
                        sp.getFoodData().setFoodLevel(20);
                    }));
                    if (k % 3 == 1) {
                        at(b + 128 + k * 15, () -> shot(String.format("lord_%s_%02d", kind.id, n)));
                    }
                }
                at(b + 120 + checks * 15 + 10, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 120 + checks * 15 + 20;
                continue;
            }
            if (set.startsWith("juggle_")) {
                // juggle_<boss>_<katana>: launch a boss, air string on it; then let it catch the player and escape
                String rest = set.substring(7);
                String bossId = rest.substring(0, rest.lastIndexOf('_')), kat = rest.substring(rest.lastIndexOf('_') + 1);
                Runnable click = () -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey());
                Runnable airClick = () -> {
                    net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey());
                    Minecraft.getInstance().options.keyAttack.setDown(true);
                };
                Runnable up = () -> Minecraft.getInstance().options.keyAttack.setDown(false);
                java.util.function.Consumer<String> look = tag -> server(sp -> {
                    var l = sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(40));
                    String b2 = l.isEmpty() ? "none" : String.format("y=%.2f hp=%d caught=%s ground=%s", l.get(0).getY() - sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) l.get(0).getX(), (int) l.get(0).getZ()), (int) l.get(0).getHealth(), com.katanaslendarias.combat.Juggle.trapped(l.get(0)), l.get(0).onGround());
                    KatanasLendarias.LOGGER.info("KLTEST juggle {} {} boss[{}] player[y={} caught={} hp={}]", bossId, tag, b2, String.format("%.2f", sp.getY()), com.katanaslendarias.combat.Juggle.trapped(sp), (int) sp.getHealth());
                });
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect give @s minecraft:resistance infinite 2 true");
                    cmd("effect give @s minecraft:regeneration infinite 1 true");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + kat + "_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                    server(sp -> sp.getPersistentData().remove("katanaslendarias_escape_cd"));
                });
                at(b + 4, () -> cmd("summon katanaslendarias:" + bossId + " ^ ^ ^3.2 {NoAI:1b}"));
                int l0 = b + 30;
                at(l0 - 2, () -> Minecraft.getInstance().options.keyDown.setDown(true));
                at(l0 - 14, click);
                for (int k = 0; k < 3; k++) {
                    at(l0 + k * 14, click);
                }
                at(l0 + 2 * 14 + 6, () -> Minecraft.getInstance().options.keyDown.setDown(false));
                for (int k = 0; k < 14; k++) {
                    final int n = k;
                    at(l0 + 2 * 14 + 2 + k * 4, () -> look.accept("t" + n));
                }
                for (int k = 0; k < 6; k++) {
                    at(l0 + 2 * 14 + 14 + k * 9, airClick);
                    at(l0 + 2 * 14 + 15 + k * 9, up);
                    final int n = k;
                    at(l0 + 2 * 14 + 18 + k * 9, () -> shot(String.format("juggle_%s_air%d", bossId, n)));
                }
                int c0 = l0 + 2 * 14 + 14 + 6 * 9 + 30;
                at(c0 - 6, () -> server(sp -> sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(40)).forEach(x -> {
                    x.setNoAi(false);
                    x.teleportTo(sp.getX() + 2, sp.getY(), sp.getZ() + 2);
                    x.setTarget(sp);
                })));
                for (int k = 0; k < 20; k++) {
                    final int n = k;
                    at(c0 + k * 5, () -> look.accept("c" + n));
                    at(c0 + k * 5 + 1, () -> {
                        if (com.katanaslendarias.combat.Juggle.trapped(Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID()))) {
                            net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.DASH.getKey());
                            shot(String.format("juggle_%s_escape%d", bossId, n));
                        }
                    });
                }
                t = c0 + 20 * 5 + 10;
                continue;
            }
            if (set.startsWith("arts_")) {
                // rhythm pause, phantom finisher (crouch string), launcher (back string) with an air cut, dash cancel
                String kat = set.substring(5);
                Runnable click = () -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey());
                java.util.function.Consumer<String> anim = tag -> server(sp -> {
                    ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(sp, ServerPlayerPatch.class);
                    KatanasLendarias.LOGGER.info("KLTEST arts {} {} anim={} y={} ground={}", kat, tag, patch.getAnimator().getPlayerFor(null).getRealAnimation().get(), String.format("%.2f", sp.getY()), sp.onGround());
                });
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode survival");
                    cmd("effect give @s minecraft:resistance infinite 4 true");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + kat + "_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                java.util.function.IntConsumer dummies = at0 -> at(at0, () -> {
                    cmd("kill @e[type=!player]");
                    cmd("summon zombie ^ ^ ^2.5 {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
                    cmd("summon husk ^1.2 ^ ^3 {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
                });
                dummies.accept(b + 4);
                int r = b + 20;
                // rhythm: four quick clicks, a beat, then one more
                for (int k = 0; k < 4; k++) {
                    at(r + k * 11, click);
                }
                at(r + 3 * 11 + 30, () -> anim.accept("before-beat"));
                at(r + 3 * 11 + 34, click);
                at(r + 3 * 11 + 38, () -> anim.accept("beat"));
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(r + 3 * 11 + 40 + k * 2, () -> shot("arts_" + kat + "_rhythm" + n));
                }
                // crouch string to its phantom finisher
                int c = r + 110;
                dummies.accept(c - 4);
                at(c - 2, () -> Minecraft.getInstance().options.keyShift.setDown(true));
                for (int k = 0; k < 9; k++) {
                    at(c + k * 10, click);
                }
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(c + 7 * 10 + 6 + k * 2, () -> shot("arts_" + kat + "_phantom" + n));
                }
                at(c + 9 * 10 + 10, () -> Minecraft.getInstance().options.keyShift.setDown(false));
                // back string: launcher, then an air cut
                int l = c + 130;
                dummies.accept(l - 4);
                at(l - 2, () -> Minecraft.getInstance().options.keyDown.setDown(true));
                for (int k = 0; k < 3; k++) {
                    at(l + k * 14, click);
                }
                for (int k = 0; k < 6; k++) {
                    final int n = k;
                    at(l + 2 * 14 + 4 + k * 4, () -> anim.accept("after-launcher" + n));
                }
                at(l + 2 * 14 + 8, () -> Minecraft.getInstance().options.keyDown.setDown(false));
                at(l + 2 * 14 + 14, () -> shot("arts_" + kat + "_launch"));
                at(l + 2 * 14 + 16, click);
                at(l + 2 * 14 + 22, () -> anim.accept("air"));
                at(l + 2 * 14 + 26, () -> shot("arts_" + kat + "_air"));
                // dash cancel: a strike, broken by the dash
                int d = l + 90;
                at(d, click);
                at(d + 4, () -> net.minecraft.client.KeyMapping.click(com.katanaslendarias.client.KLHud.DASH.getKey()));
                at(d + 8, () -> anim.accept("dash"));
                at(d + 10, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST arts {} dash cooldown left={}", kat, sp.getPersistentData().getLong("katanaslendarias_cd_0") - sp.level().getGameTime())));
                t = d + 40;
                continue;
            }
            if (set.startsWith("combo_")) {
                // the left-click string of one katana: real attack clicks, logging which strike plays each time
                String rest = set.substring(6);
                String mode = rest.startsWith("low_") ? "low" : rest.startsWith("back_") ? "back" : "";
                String kat = mode.isEmpty() ? rest : rest.substring(mode.length() + 1);
                at(b + 18, () -> {
                    Minecraft.getInstance().options.keyShift.setDown(mode.equals("low"));
                    Minecraft.getInstance().options.keyDown.setDown(mode.equals("back"));
                });
                at(b + 20 + 15 * 11 + 5, () -> {
                    Minecraft.getInstance().options.keyShift.setDown(false);
                    Minecraft.getInstance().options.keyDown.setDown(false);
                });
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + kat + "_katana");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> {
                    cmd("summon zombie ^ ^ ^3 {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
                    cmd("summon husk ^1.5 ^ ^4 {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
                    cmd("summon husk ^-1.5 ^ ^4 {NoAI:1b,PersistenceRequired:1b,Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000}]}");
                });
                for (int k = 0; k < 15; k++) {
                    final int n = k;
                    at(b + 20 + k * 11, () -> net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyAttack.getKey()));
                    at(b + 26 + k * 11, () -> server(sp -> {
                        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(sp, ServerPlayerPatch.class);
                        String a = "?";
                        try {
                            a = String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().get());
                        } catch (Exception e) {
                            a = "err " + e;
                        }
                        KatanasLendarias.LOGGER.info("KLTEST combo {}{} click{} anim={}", mode, kat, n, a);
                    }));
                    if (k % 2 == 0) {
                        at(b + 25 + k * 11, () -> shot(String.format("combo_%s%s_%02d", mode, kat, n)));
                    }
                }
                t = b + 20 + 15 * 11 + 20;
                continue;
            }
            if (set.equals("wanderer")) {
                // the Wanderer's Katana: sharpened through the crafting rule, each technique learned in turn and used on dummies
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("gamemode creative");
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 4, () -> server(sp -> {
                    var l = sp.serverLevel();
                    net.minecraft.world.item.ItemStack k = new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.HAGANE_KATANA.get());
                    net.minecraft.world.item.ItemStack[] stones = {new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.WHETSTONE.get()),
                        new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.DIAMOND_WHETSTONE.get()),
                        new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.NETHERITE_WHETSTONE.get())};
                    StringBuilder log = new StringBuilder();
                    for (int i = 0; i < 17; i++) {
                        int lv = com.katanaslendarias.item.WandererKatanaItem.sharpness(k);
                        var in = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(k, stones[Math.min(2, lv / 5)]));
                        var r = l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, in, l);
                        boolean wrong = !l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                            net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(k, stones[(Math.min(2, lv / 5) + 1) % 3])), l).isEmpty();
                        if (r.isEmpty()) {
                            log.append(" L").append(lv).append(":end");
                            break;
                        }
                        k = r.get().value().assemble(in, l.registryAccess());
                        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, k);
                        double dmg = 1 + k.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                            .modifiers().stream().filter(m -> m.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)).mapToDouble(m -> m.modifier().amount()).sum();
                        log.append(" L").append(lv + 1).append("=").append(dmg).append(wrong ? "(WRONG STONE ACCEPTED)" : "");
                    }
                    KatanasLendarias.LOGGER.info("KLTEST wanderer sharpen:{}", log);
                    // techniques: a 3-star first, then a 2-star (must be refused), then 4 and 5
                    String learn = "";
                    for (com.katanaslendarias.item.Technique t2 : new com.katanaslendarias.item.Technique[] {com.katanaslendarias.item.Technique.RAIKO, com.katanaslendarias.item.Technique.HOMURA,
                        com.katanaslendarias.item.Technique.RAIKO, com.katanaslendarias.item.Technique.MIKAZUKI, com.katanaslendarias.item.Technique.TENBATSU}) {
                        var sc = com.katanaslendarias.item.TechniqueScrollItem.of(com.katanaslendarias.registry.KLItems.TECHNIQUE_SCROLL.get(), t2);
                        var in = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(k, sc));
                        var r = l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, in, l);
                        if (r.isPresent()) {
                            k = r.get().value().assemble(in, l.registryAccess());
                        }
                        learn += " " + t2.id + (r.isPresent() ? ":ok" : ":refused") + "->" + com.katanaslendarias.item.WandererKatanaItem.technique(k).id;
                    }
                    KatanasLendarias.LOGGER.info("KLTEST wanderer learn:{}", learn);
                }));
                com.katanaslendarias.item.Technique[] all = com.katanaslendarias.item.Technique.values();
                for (int i = 0; i < all.length; i++) {
                    final com.katanaslendarias.item.Technique tq = all[i];
                    int s0 = b + 10 + i * 70;
                    at(s0, () -> {
                        dummies();
                        server(sp -> {
                            var k = new net.minecraft.world.item.ItemStack(com.katanaslendarias.registry.KLItems.HAGANE_KATANA.get());
                            com.katanaslendarias.item.WandererKatanaItem.sharpen(k, 8);
                            k.set(com.katanaslendarias.registry.KLData.TECHNIQUE.get(), tq.id);
                            sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, k);
                            sp.getPersistentData().remove("katanaslendarias_cd_1");
                        });
                    });
                    at(s0 + 20, () -> server(sp -> {
                        com.katanaslendarias.combat.KLPowers.use(sp, com.katanaslendarias.combat.KLPowers.POWER_A);
                        KatanasLendarias.LOGGER.info("KLTEST wanderer used {}", tq.id);
                    }));
                    at(s0 + 34, () -> shot("wanderer_" + tq.id));
                    at(s0 + 60, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST wanderer {} mobs left {}", tq.id,
                        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(30)).size())));
                }
                t = b + 10 + all.length * 70 + 10;
                continue;
            }
            if (set.equals("shrine")) {
                // a shrine on open ground, seen from the four corners
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                });
                at(b + 4, () -> cmd("place feature katanaslendarias:sealed_shrine ~ ~ ~6"));
                for (int k = 0; k < 4; k++) {
                    final int n = k;
                    at(b + 10 + k * 8, () -> {
                        var p = Minecraft.getInstance().player;
                        double ang = n * Math.PI / 2 + 0.6;
                        net.minecraft.world.phys.Vec3 c = p.position().add(0, 3, 6), eye = c.add(Math.cos(ang) * 16, 6, Math.sin(ang) * 15), d = c.subtract(eye);
                        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                        com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                    });
                    at(b + 15 + k * 8, () -> shot("shrine_" + n));
                }
                at(b + 46, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 50;
                continue;
            }
            if (set.equals("boss")) {
                // the seal, the ritual, the three phases (pushed along with blows), the drops
                at(b - 10, () -> {
                    if (Minecraft.getInstance().player.isDeadOrDying()) {
                        Minecraft.getInstance().player.respawn();
                    }
                });
                at(b, () -> {
                    arena();
                    cmd("kill @e[type=!player]");
                    cmd("effect clear @s minecraft:resistance");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:sakura_katana");
                    for (String q : new String[] {"head", "chest", "legs", "feet"}) {
                        cmd("item replace entity @s armor." + q + " with minecraft:netherite_" + (q.equals("head") ? "helmet" : q.equals("chest") ? "chestplate" : q.equals("legs") ? "leggings" : "boots") + "[enchantments={levels:{protection:3}}]");
                    }
                    camera(CameraType.THIRD_PERSON_BACK);
                });
                at(b + 8, () -> {
                    // a still camera beside the arena: both fighters in the frame
                    var p = Minecraft.getInstance().player;
                    net.minecraft.world.phys.Vec3 f = p.getLookAngle().multiply(1, 0, 1).normalize(), side = new net.minecraft.world.phys.Vec3(-f.z, 0, f.x);
                    net.minecraft.world.phys.Vec3 eye = p.position().add(f.scale(5)).add(side.scale(17)).add(0, 6, 0), look = p.position().add(f.scale(5)).add(0, 2.5, 0), d = look.subtract(eye);
                    float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                    com.katanaslendarias.client.fx.CineCamera.photo = () -> new com.katanaslendarias.client.fx.CineCamera.View(eye, yaw, pitch, 0);
                });
                at(b + 6, () -> server(sp -> com.katanaslendarias.entity.TempleBoss.ritual(sp.serverLevel(), sp.position().add(sp.getLookAngle().multiply(1, 0, 1).normalize().scale(10)), com.katanaslendarias.entity.BossKind.KAGEMARU, true)));
                for (int k = 0; k < 8; k++) {
                    final int n = k;
                    at(b + 20 + k * 12, () -> shot(String.format("boss_a%02d", n)));
                }
                for (int k = 0; k < 64; k++) {
                    final int n = k;
                    at(b + 130 + k * 15, () -> server(sp -> {
                        var l = sp.serverLevel().getEntitiesOfClass(com.katanaslendarias.entity.TempleBoss.class, sp.getBoundingBox().inflate(80));
                        if (l.isEmpty()) {
                            KatanasLendarias.LOGGER.info("KLTEST boss gone t{} drops: {}", n, sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(80)).stream().map(i -> i.getItem().toString()).toList());
                            return;
                        }
                        var boss = l.get(0);
                        sp.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, boss.getEyePosition());
                        if (n > 4) {
                            boss.invulnerableTime = 0;
                            boss.hurt(sp.damageSources().playerAttack(sp), 80);
                        }
                        if (sp.isDeadOrDying()) {
                            KatanasLendarias.LOGGER.info("KLTEST boss t{} PLAYER DIED", n);
                            Minecraft.getInstance().execute(() -> Minecraft.getInstance().player.respawn());
                            return;
                        }
                        KatanasLendarias.LOGGER.info("KLTEST boss t{} hp={} target={} playerHp={} dist={}", n, (int) boss.getHealth(), boss.getTarget() == sp, sp.getHealth(), (int) boss.distanceTo(sp));
                        sp.setHealth(sp.getMaxHealth());
                        sp.getFoodData().setFoodLevel(20);
                    }));
                    if (k % 2 == 1) {
                        at(b + 138 + k * 15, () -> shot(String.format("boss_b%02d", n)));
                    }
                }
                at(b + 130 + 64 * 15 + 10, () -> com.katanaslendarias.client.fx.CineCamera.photo = null);
                t = b + 130 + 64 * 15 + 20;
                continue;
            }
            if (set.equals("stats")) {
                for (String st : new String[] {"storm", "crimson", "aurum", "dragon", "sakura", "bell", "phoenix", "chrono"}) {
                    at(t, () -> cmd("item replace entity @s weapon.mainhand with katanaslendarias:" + st + "_katana"));
                    at(t + 8, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST {} damage={}", st, sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))));
                    t += 10;
                }
                at(t, () -> cmd("effect clear @s minecraft:resistance"));
                for (String st : new String[] {"tsubame", "oni", "shogun"}) {
                    at(t, () -> wear(st));
                    at(t + 12, () -> server(sp -> {
                        for (float q : new float[] {10, 30}) {
                            sp.setHealth(20);
                            sp.invulnerableTime = 0;
                            sp.hurt(sp.damageSources().mobAttack(new net.minecraft.world.entity.monster.Zombie(sp.serverLevel())), q);
                            KatanasLendarias.LOGGER.info("KLTEST {} blow {} lost {} armor={}", st, q, 20 - sp.getHealth(), sp.getArmorValue());
                        }
                        sp.setHealth(20);
                    }));
                    t += 20;
                }
                // the phoenix: the first fatal blow is survived, the second (right after its protection) is not
                at(t, () -> {
                    cmd("item replace entity @s armor.head with air");
                    cmd("item replace entity @s armor.chest with air");
                    cmd("item replace entity @s armor.legs with air");
                    cmd("item replace entity @s armor.feet with air");
                    cmd("item replace entity @s weapon.mainhand with katanaslendarias:chrono_katana");
                });
                at(t + 60, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST rewind from {} hp={}", sp.blockPosition(), sp.getHealth())));
                at(t + 62, () -> server(sp -> {
                    sp.setHealth(5);
                    sp.teleportTo(sp.getX() + 9, sp.getY() + 3, sp.getZ());
                }));
                at(t + 70, () -> server(sp -> {
                    KatanasLendarias.LOGGER.info("KLTEST rewind moved to {} hp={}", sp.blockPosition(), sp.getHealth());
                    com.katanaslendarias.combat.KLPowers.use(sp, 2);
                }));
                at(t + 90, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST rewind back at {} hp={}", sp.blockPosition(), sp.getHealth())));
                at(t + 92, () -> cmd("item replace entity @s weapon.mainhand with katanaslendarias:phoenix_katana"));
                for (int q : new int[] {100, 110, 190}) {
                    at(t + q, () -> server(sp -> {
                        sp.invulnerableTime = 0;
                        sp.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
                        sp.hurt(sp.damageSources().mobAttack(new net.minecraft.world.entity.monster.Zombie(sp.serverLevel())), 5000);
                        KatanasLendarias.LOGGER.info("KLTEST fatal blow at +{}: alive={} hp={}", q, sp.isAlive(), sp.getHealth());
                    }));
                }
                at(t + 106, () -> shot("reborn"));
                at(t + 200, () -> Minecraft.getInstance().player.respawn());
                t += 240;
                continue;
            }
            if (set.equals("katana")) {
                at(b, () -> camera(CameraType.THIRD_PERSON_FRONT));
                at(b + 20, () -> shot("k_00_sheathed_front"));
                at(b + 21, () -> camera(CameraType.THIRD_PERSON_BACK));
                at(b + 26, () -> shot("k_01_sheathed_back"));
                at(b + 27, () -> camera(CameraType.THIRD_PERSON_FRONT));
                at(b + 30, () -> play(() -> KLAnimations.IAI));
                for (int i = 1; i < 8; i++) {
                    final int n = i;
                    at(b + 30 + i * 2, () -> shot("k_02_iai_" + n));
                }
                at(b + 70, () -> shot("k_03_kamae_front"));
                at(b + 71, () -> camera(CameraType.THIRD_PERSON_BACK));
                at(b + 76, () -> shot("k_04_kamae_back"));
                at(b + 77, () -> camera(CameraType.THIRD_PERSON_FRONT));
                for (int i = 0; i < 26; i++) {
                    final int n = i;
                    at(b + 122 + i * 3, () -> shot(String.format("k_05_noto_%02d", n)));
                }
                at(b + 215, () -> Minecraft.getInstance().options.keyUp.setDown(true));
                at(b + 230, () -> shot("k_06_walk"));
                at(b + 231, () -> Minecraft.getInstance().options.keySprint.setDown(true));
                at(b + 246, () -> shot("k_07_run"));
                at(b + 250, () -> play(() -> KLAnimations.IAI));
                for (int i = 0; i < 12; i++) {
                    final int n = i;
                    at(b + 370 + i * 3, () -> shot(String.format("k_08_quick_%02d", n)));
                }
                at(b + 410, () -> {
                    Minecraft.getInstance().options.keyUp.setDown(false);
                    Minecraft.getInstance().options.keySprint.setDown(false);
                    Minecraft.getInstance().player.getInventory().selected = 4;
                });
                at(b + 430, () -> shot("k_09_other_slot"));
                at(b + 431, () -> {
                    Minecraft.getInstance().player.getInventory().selected = 0;
                    camera(CameraType.FIRST_PERSON);
                });
                at(b + 450, () -> shot("k_10_fp_sheathed"));
                at(b + 451, () -> play(() -> KLAnimations.IAI));
                at(b + 459, () -> shot("k_11_fp_iai"));
                at(b + 490, () -> shot("k_12_fp_drawn"));
                t = b + 500;
                continue;
            }
            at(b, () -> {
                arena();
                for (String[] q : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) {
                    cmd("item replace entity @s armor." + q[0] + " with katanaslendarias:" + set + "_" + q[1]);
                }
                camera(CameraType.THIRD_PERSON_FRONT);
            });
            at(b + 16, () -> shot(set + "_00_front"));
            at(b + 17, () -> camera(CameraType.THIRD_PERSON_BACK));
            at(b + 22, () -> shot(set + "_01_back"));
            at(b + 23, DevAutoTest::dummies);
            int n = com.katanaslendarias.armor.ArmorSet.valueOf(set.toUpperCase(java.util.Locale.ROOT)).powers();
            int[] when = {4, 8, 12, 17, 22, 28, 36, 46};
            for (int q = 0; q < n; q++) {
                final int power = q, start = b + 30 + q * 75;
                at(start - 6, () -> {
                    arena();
                    camera(power % 2 == 0 ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
                    dummies();
                });
                if (set.equals("amaterasu") && power == 2) {
                    // through the eyes of the player: the target is seen, the mirror is not in the way
                    at(start - 3, () -> camera(CameraType.FIRST_PERSON));
                }
                at(start, () -> server(sp -> com.katanaslendarias.combat.ArmorPowers.use(sp, power)));
                for (int i = 0; i < when.length; i++) {
                    final int m = i;
                    at(start + when[i], () -> shot(set + "_p" + power + "_" + m));
                }
            }
            at(b + 25 + n * 75, () -> server(sp -> KatanasLendarias.LOGGER.info("KLTEST {} landed hp={} y={} flying={} fps={}", set, sp.getHealth(), sp.getY(), sp.getAbilities().flying, Minecraft.getInstance().getFps())));
            t = b + 45 + n * 75;
        }
        at(t + 10, () -> Minecraft.getInstance().stop());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        if (tick < 0) {
            build();
            STEPS.sort((a, b) -> Integer.compare(a.at, b.at));
        }
        tick++;
        if (com.katanaslendarias.client.fx.CineCamera.active()) {
            int[] c = com.katanaslendarias.client.fx.CineCamera.clock();
            int f = c[1], every = Integer.getInteger("kl.film", 0);
            if (every > 0 && c[0] % every == 0) {
                shot(current + "_f" + String.format("%03d", c[0]));
            }
            if (c[2] < 0 && (c[0] == 12 || c[0] == f * 35 / 100 || c[0] == f * 55 / 100 || c[0] == f * 80 / 100 || c[0] == f - 8)
                || c[2] == 2 || c[2] == 12 || c[2] == 32 || c[2] == 60 || c[2] == 95) {
                KatanasLendarias.LOGGER.info("KLTEST {} fps={} film={}/{}", current, mc.getFps(), c[0], c[2]);
                shot(current + (c[2] < 0 ? "_a" : "_b") + String.format("%03d", c[2] < 0 ? c[0] : c[2]));
            }
            wasFilm = true;
        } else if (wasFilm) {
            wasFilm = false;
            after = tick + 25;
        }
        if (tick == after) {
            shot(current + "_c");
        }
        while (next < STEPS.size() && STEPS.get(next).at <= tick) {
            try {
                STEPS.get(next).action.run();
            } catch (Throwable e) {
                KatanasLendarias.LOGGER.error("autotest step failed", e);
            }
            next++;
        }
    }
}
