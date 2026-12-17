package com.katanaslendarias.mixin;

import com.katanaslendarias.world.KLLands;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the overworld that the six lands of the temples exist, so their features and temples are known to it, without letting the
 * climate noise ever choose them: their point has a large offset, so another biome is always closer. Where they really are is
 * decided by {@link KLLands} (wide lands around the temples), painted over the noise by {@link LandsMixin}.
 */
@Mixin(OverworldBiomeBuilder.class)
public abstract class SakuraPlainsMixin {
    @Inject(method = "addBiomes", at = @At("TAIL"))
    private void katanaslendarias$lands(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> out, CallbackInfo ci) {
        if (!com.katanaslendarias.world.SakuraPlains.enabled) {
            return;
        }
        for (KLLands.Land l : KLLands.Land.values()) {
            out.accept(Pair.of(Climate.parameters(0, 0, 0, 0, 0, 0, 3.0F), l.key));
        }
    }
}
