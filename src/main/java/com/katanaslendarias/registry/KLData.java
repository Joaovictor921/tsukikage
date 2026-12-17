package com.katanaslendarias.registry;

import com.katanaslendarias.KatanasLendarias;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What a Wanderer's Katana, a technique scroll and a lord's seal remember. */
public final class KLData {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, KatanasLendarias.MODID);

    /** the technique written on a scroll; on a katana, the one in its basic slot (kept for older versions) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TECHNIQUE = COMPONENTS.register("technique",
        () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** how many times the Wanderer's Katana was sharpened (0 to 25) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SHARPNESS = COMPONENTS.register("sharpness",
        () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 25)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** the four techniques of the Wanderer's Katana: basic, intermediate, intermediate, ultimate ("" for an empty slot) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> TECH_SLOTS = COMPONENTS.register("tech_slots",
        () -> DataComponentType.<List<String>>builder().persistent(Codec.STRING.listOf())
            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());

    /** the lord a seal calls back */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BOSS = COMPONENTS.register("boss",
        () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    private KLData() {
    }
}
