package com.katanaslendarias.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What the world remembers: the Demon King (there is only one, and he can only be called back once he has fallen) and how many
 * times each lord has fallen, for every fall makes him come back stronger.
 */
public final class KLWorldData extends SavedData {
    public enum Shuten {
        SEALED, AWAKE, FALLEN
    }

    private Shuten shuten = Shuten.SEALED;
    private final java.util.Map<String, Integer> defeats = new java.util.HashMap<>();

    public static KLWorldData of(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(KLWorldData::new, KLWorldData::load, null), "katanaslendarias");
    }

    private static KLWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        KLWorldData d = new KLWorldData();
        d.shuten = Shuten.values()[Math.max(0, Math.min(2, tag.getInt("Shuten")))];
        CompoundTag f = tag.getCompound("Defeats");
        for (String k : f.getAllKeys()) {
            d.defeats.put(k, f.getInt(k));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Shuten", this.shuten.ordinal());
        CompoundTag f = new CompoundTag();
        this.defeats.forEach(f::putInt);
        tag.put("Defeats", f);
        return tag;
    }

    public Shuten shuten() {
        return this.shuten;
    }

    /** how many times this lord has fallen in this world */
    public int defeats(String kind) {
        return this.defeats.getOrDefault(kind, 0);
    }

    public int defeated(String kind) {
        int n = defeats(kind) + 1;
        this.defeats.put(kind, n);
        this.setDirty();
        return n;
    }

    public void shuten(Shuten s) {
        this.shuten = s;
        this.setDirty();
    }
}
