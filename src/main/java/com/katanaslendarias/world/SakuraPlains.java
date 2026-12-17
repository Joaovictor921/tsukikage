package com.katanaslendarias.world;

/** Whether the Sakura Plains may take the place of warm plains: only once the mod is loaded and its biome exists. */
public final class SakuraPlains {
    /** off while the game validates its own built-in registries at start-up, where the mod's biome does not exist */
    public static volatile boolean enabled;

    private SakuraPlains() {
    }
}
