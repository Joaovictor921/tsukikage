package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * The six lands of the temples, as wide regions instead of small patches. The world is cut into cells of 2048 blocks; most cells
 * on land hold one land, a rounded region some 900 to 1600 blocks across around a point near the middle of the cell, and the
 * temple of that land stands on that point: one temple per land, far from the next. The climate at the point chooses the land
 * (snow where it is cold, volcanoes where it is hot and dry, bamboo where it is hot and wet, the dragon forest where it is wet,
 * the sakura plains elsewhere); there is only one Demon Land in the world, two cells away from the centre.
 */
@EventBusSubscriber(modid = KatanasLendarias.MODID)
public final class KLLands {
    public static final int CELL = 2048, CELL_CHUNKS = CELL / 16;
    private static final int MARGIN = 830;

    public enum Land {
        SAKURA("sakura_plains", Biomes.PLAINS), SNOW("eternal_snow", Biomes.SNOWY_PLAINS), BAMBOO("shadow_bamboo", Biomes.BAMBOO_JUNGLE),
        DRAGON("dragon_forest", Biomes.OLD_GROWTH_BIRCH_FOREST), VOLCANO("volcanic_lands", Biomes.DESERT), DEMON("demon_land", Biomes.DARK_FOREST);

        public final ResourceKey<Biome> key;
        /** what the game would put there on its own, for the small patches outside the lands */
        public final ResourceKey<Biome> plain;

        Land(String id, ResourceKey<Biome> plain) {
            this.key = ResourceKey.create(Registries.BIOME, KatanasLendarias.id(id));
            this.plain = plain;
        }
    }

    /** biomes the lands leave alone: the sea and the caves (a river through a land takes its colours) */
    private static final Set<ResourceKey<Biome>> KEEP = Set.of(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.FROZEN_OCEAN,
        Biomes.DEEP_FROZEN_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN, Biomes.MUSHROOM_FIELDS,
        Biomes.DEEP_DARK, Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES);

    private static volatile long seed;
    private static volatile boolean ready;
    private static final Map<Long, Cell> CELLS = new ConcurrentHashMap<>();
    private static volatile long[] demon;

    record Cell(int x, int z, double r, double p1, double p2, double p3, Land land) {
    }

    private KLLands() {
    }

    @SubscribeEvent
    public static void start(ServerAboutToStartEvent event) {
        reset(event.getServer().getWorldData().worldGenOptions().seed());
    }

    static synchronized void reset(long s) {
        seed = s;
        CELLS.clear();
        demon = null;
        ready = true;
    }

    // ------------------------------------------------------------------ the shape of a cell (only from the seed)

    private static long mix(long s, int cx, int cz, int salt) {
        long h = s ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    /** the point at the heart of a cell, where its temple stands (block x, z) */
    public static int[] center(long s, int cx, int cz) {
        int span = CELL - 2 * MARGIN;
        return new int[] {cx * CELL + MARGIN + (int) (unit(mix(s, cx, cz, 1)) * span), cz * CELL + MARGIN + (int) (unit(mix(s, cx, cz, 2)) * span)};
    }

    /** the centre of the cell this block is in */
    public static int[] centerAt(long s, int x, int z) {
        return center(s, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
    }

    // ------------------------------------------------------------------ the land of a cell (the seed and the climate)

    private static double climate(Climate.Sampler sampler, int x, int z, int which) {
        Climate.TargetPoint t = sampler.sample(x >> 2, 16, z >> 2);
        long v = switch (which) {
            case 0 -> t.temperature();
            case 1 -> t.humidity();
            default -> t.continentalness();
        };
        return Climate.unquantizeCoord(v);
    }

    /** the land the climate at the cell's heart asks for, or null at sea and in the few cells left wild */
    private static Land byClimate(Climate.Sampler sampler, long s, int cx, int cz) {
        int[] c = center(s, cx, cz);
        if (climate(sampler, c[0], c[1], 2) < -0.11 || unit(mix(s, cx, cz, 3)) < 0.25) {
            return null;
        }
        double t = climate(sampler, c[0], c[1], 0), h = climate(sampler, c[0], c[1], 1);
        if (t < -0.45) {
            return Land.SNOW;
        }
        if (t > 0.55) {
            return h > 0.1 ? Land.BAMBOO : Land.VOLCANO;
        }
        if (h > 0.1) {
            return Land.DRAGON;
        }
        if (h < -0.1) {
            return Land.SAKURA;
        }
        return t > 0.2 ? Land.SAKURA : Land.DRAGON;
    }

    /** the one cell of the Demon Land: the first cell on land, in an order the seed chooses, two (or more) cells from the centre */
    private static long[] demonCell(Climate.Sampler sampler) {
        long[] d = demon;
        if (d != null) {
            return d;
        }
        long s = seed;
        for (int ring = 2; ring <= 6; ring++) {
            List<int[]> cells = new ArrayList<>();
            for (int cx = -ring; cx <= ring; cx++) {
                for (int cz = -ring; cz <= ring; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) == ring) {
                        cells.add(new int[] {cx, cz});
                    }
                }
            }
            cells.sort((a, b) -> Long.compare(mix(s, a[0], a[1], 7), mix(s, b[0], b[1], 7)));
            for (int[] c : cells) {
                int[] p = center(s, c[0], c[1]);
                if (climate(sampler, p[0], p[1], 2) >= -0.11) {
                    demon = d = new long[] {c[0], c[1]};
                    return d;
                }
            }
        }
        demon = d = new long[] {2, 0};
        return d;
    }

    static Cell cell(Climate.Sampler sampler, int cx, int cz) {
        long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Cell c = CELLS.get(key);
        if (c != null) {
            return c;
        }
        long s = seed;
        long[] d = demonCell(sampler);
        Land land = d[0] == cx && d[1] == cz ? Land.DEMON : byClimate(sampler, s, cx, cz);
        int[] p = center(s, cx, cz);
        double r = 440 + unit(mix(s, cx, cz, 4)) * 180;
        c = new Cell(p[0], p[1], r, unit(mix(s, cx, cz, 5)) * 6.283, unit(mix(s, cx, cz, 6)) * 6.283, unit(mix(s, cx, cz, 8)) * 6.283, land);
        CELLS.put(key, c);
        return c;
    }

    /** the land at this block, or null outside every land */
    public static Land landAt(Climate.Sampler sampler, int x, int z) {
        Cell c = cell(sampler, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        if (c.land == null) {
            return null;
        }
        double dx = x - c.x, dz = z - c.z, d2 = dx * dx + dz * dz, max = c.r * 1.32;
        if (d2 > max * max) {
            return null;
        }
        double a = Math.atan2(dz, dx);
        double r = c.r * (1 + 0.16 * Math.sin(3 * a + c.p1) + 0.10 * Math.sin(5 * a + c.p2) + 0.06 * Math.sin(8 * a + c.p3));
        return d2 < r * r ? c.land : null;
    }

    /** What the biome source answers at this quart: inside a land, everything but the sea and the caves becomes it. */
    public static Holder<Biome> pick(Map<ResourceKey<Biome>, Holder<Biome>> known, int qx, int qz, Climate.Sampler sampler, Holder<Biome> chosen) {
        if (!ready || !known.containsKey(Land.SAKURA.key)) {
            return chosen;
        }
        ResourceKey<Biome> k = chosen.unwrapKey().orElse(null);
        if (k == null) {
            return chosen;
        }
        Holder<Biome> out = chosen;
        if (KEEP.contains(k)) {
            return out;
        }
        Land land = landAt(sampler, qx << 2, qz << 2);
        if (land == null) {
            return out;
        }
        Holder<Biome> h = known.get(land.key);
        return h != null ? h : out;
    }

    public static long seed() {
        return seed;
    }
}
