package com.katanaslendarias.world;

import com.katanaslendarias.KatanasLendarias;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Where the great temples stand: one chunk per cell of {@link KLLands}, at the heart of its land. The temple of a land only rises
 * where its biome is, so each land gets exactly one. It is a random spread of one cell, so /locate finds them as usual.
 */
public class LandPlacement extends RandomSpreadStructurePlacement {
    public static final DeferredRegister<StructurePlacementType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, KatanasLendarias.MODID);
    public static final MapCodec<LandPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("salt").forGetter(LandPlacement::salt))
        .apply(i, LandPlacement::new));
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<LandPlacement>> TYPE = TYPES.register("land_center", () -> () -> CODEC);

    public LandPlacement(int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, Optional.empty(), KLLands.CELL_CHUNKS, KLLands.CELL_CHUNKS / 3, RandomSpreadType.LINEAR);
    }

    @Override
    public int salt() {
        return super.salt();
    }

    /** like the game's random spread, it is asked with the coordinates of any chunk of the cell */
    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        int[] c = KLLands.center(seed, Math.floorDiv(chunkX, KLLands.CELL_CHUNKS), Math.floorDiv(chunkZ, KLLands.CELL_CHUNKS));
        return new ChunkPos(c[0] >> 4, c[1] >> 4);
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE.get();
    }
}
