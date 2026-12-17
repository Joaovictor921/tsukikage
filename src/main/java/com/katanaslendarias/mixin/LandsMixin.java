package com.katanaslendarias.mixin;

import com.katanaslendarias.world.KLLands;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The wide lands of the temples (see {@link KLLands}): painted over what the climate noise chose. */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class LandsMixin {
    @Shadow
    private Climate.ParameterList<Holder<Biome>> parameters() {
        throw new AssertionError();
    }

    @Unique
    private volatile Map<ResourceKey<Biome>, Holder<Biome>> katanaslendarias$known;

    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("RETURN"), cancellable = true)
    private void katanaslendarias$lands(int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
        Map<ResourceKey<Biome>, Holder<Biome>> known = this.katanaslendarias$known;
        if (known == null) {
            known = new HashMap<>();
            for (var pair : this.parameters().values()) {
                Holder<Biome> h = pair.getSecond();
                Map<ResourceKey<Biome>, Holder<Biome>> m = known;
                h.unwrapKey().ifPresent(k -> m.putIfAbsent(k, h));
            }
            this.katanaslendarias$known = known;
        }
        Holder<Biome> chosen = cir.getReturnValue();
        Holder<Biome> out = KLLands.pick(known, x, z, sampler, chosen);
        if (out != chosen) {
            cir.setReturnValue(out);
        }
    }
}
