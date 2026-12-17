package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What a Wanderer's Katana and a technique scroll remember. */
public final class KLData {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, KatanasLendarias.MODID);

    /** the technique written on a scroll, or learned by a katana */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TECHNIQUE = COMPONENTS.register("technique",
        () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** how many times the Wanderer's Katana was sharpened (0 to 15) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SHARPNESS = COMPONENTS.register("sharpness",
        () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 15)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private KLData() {
    }
}
