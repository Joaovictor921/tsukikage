package com.katanaslendarias.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What the world remembers about the Demon King: there is only one, and he can only be called back once he has fallen. */
public final class KLWorldData extends SavedData {
    public enum Shuten {
        SEALED, AWAKE, FALLEN
    }

    private Shuten shuten = Shuten.SEALED;

    public static KLWorldData of(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(KLWorldData::new, KLWorldData::load, null), "katanaslendarias");
    }

    private static KLWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        KLWorldData d = new KLWorldData();
        d.shuten = Shuten.values()[Math.max(0, Math.min(2, tag.getInt("Shuten")))];
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Shuten", this.shuten.ordinal());
        return tag;
    }

    public Shuten shuten() {
        return this.shuten;
    }

    public void shuten(Shuten s) {
        this.shuten = s;
        this.setDirty();
    }
}
