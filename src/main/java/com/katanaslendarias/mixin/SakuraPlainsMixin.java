package com.katanaslendarias.mixin;

import com.katanaslendarias.KatanasLendarias;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Sakura Plains: where the overworld would place warm plains on the "strange" side of the weirdness noise, cherry trees grow
 * over open grass instead. Only new chunks of worlds with the normal overworld are touched.
 */
@Mixin(OverworldBiomeBuilder.class)
public abstract class SakuraPlainsMixin {
    private static ResourceKey<Biome> key(String id) {
        return ResourceKey.create(Registries.BIOME, KatanasLendarias.id(id));
    }

    private static final ResourceKey<Biome> SAKURA_PLAINS = key("sakura_plains"), ETERNAL_SNOW = key("eternal_snow"), SHADOW_BAMBOO = key("shadow_bamboo"),
        DRAGON_FOREST = key("dragon_forest"), VOLCANIC_LANDS = key("volcanic_lands"), DEMON_LAND = key("demon_land");

    /**
     * Warm plains, snowy plains, deserts and dark forests on the "strange" side of the weirdness noise, every bamboo jungle and
     * every old birch forest become the six lands of the temples.
     */
    @Inject(method = "pickMiddleBiome", at = @At("RETURN"), cancellable = true)
    private void katanaslendarias$lands(int temperature, int humidity, Climate.Parameter weirdness, CallbackInfoReturnable<ResourceKey<Biome>> cir) {
        if (!com.katanaslendarias.world.SakuraPlains.enabled) {
            return;
        }
        ResourceKey<Biome> b = cir.getReturnValue();
        boolean strange = weirdness.max() > 0;
        if (b == Biomes.PLAINS && temperature == 2 && strange) {
            cir.setReturnValue(SAKURA_PLAINS);
        } else if (b == Biomes.SNOWY_PLAINS && strange) {
            cir.setReturnValue(ETERNAL_SNOW);
        } else if (b == Biomes.BAMBOO_JUNGLE) {
            cir.setReturnValue(SHADOW_BAMBOO);
        } else if (b == Biomes.OLD_GROWTH_BIRCH_FOREST) {
            cir.setReturnValue(DRAGON_FOREST);
        } else if (b == Biomes.DESERT && strange) {
            cir.setReturnValue(VOLCANIC_LANDS);
        } else if (b == Biomes.DARK_FOREST && strange) {
            cir.setReturnValue(DEMON_LAND);
        }
    }
}
