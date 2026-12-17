package com.katanaslendarias.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Gives a biome its own ground: on every column of the chunk that belongs to the biome, the grass, dirt or sand on top becomes one
 * of the given blocks (in patches, not noise), and the soil under it the given block.
 */
public class SurfacePaintFeature extends Feature<SurfacePaintFeature.Config> {
    public record Config(ResourceLocation biome, List<BlockState> top, BlockState under) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(ResourceLocation.CODEC.fieldOf("biome").forGetter(Config::biome),
            BlockState.CODEC.listOf().fieldOf("top").forGetter(Config::top), BlockState.CODEC.fieldOf("under").forGetter(Config::under)).apply(i, Config::new));
    }

    public SurfacePaintFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        long salt = level.getSeed() ^ 0x7A11L;
        boolean any = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = x0 + dx, z = z0 + dz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                BlockPos p = new BlockPos(x, y, z);
                if (!level.getBiome(p).is(c.biome())) {
                    continue;
                }
                BlockState s = level.getBlockState(p);
                if (!(s.is(BlockTags.DIRT) || s.is(Blocks.SAND) || s.is(Blocks.RED_SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK))) {
                    continue;
                }
                // patches a few blocks wide: the same block over neighbouring columns
                RandomSource r = RandomSource.create(salt ^ ((long) (x >> 2) * 341873128712L + (long) (z >> 2) * 132897987541L));
                level.setBlock(p, c.top().get(r.nextInt(c.top().size())), 2);
                for (int d = 1; d <= 3; d++) {
                    BlockPos q = p.below(d);
                    if (level.getBlockState(q).is(BlockTags.DIRT)) {
                        level.setBlock(q, c.under(), 2);
                    }
                }
                any = true;
            }
        }
        return any;
    }
}
