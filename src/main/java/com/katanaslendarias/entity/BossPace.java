package com.katanaslendarias.entity;

/** Times in server ticks. Keep the cut spacing in sync with TempleModel. */
final class BossPace {
    static final int REST = 40;

    static final float DAMAGE = 0.72F;

    private BossPace() {}

    static int cuts(boolean boss, int phase) {
        return Math.min(4, Math.max(3, phase + (boss ? 2 : 1)));
    }

    static int cutAt(int index) {
        return 3 + 7 * index;
    }

    static int recovery(int count) {
        // The scheduler decrements busy and returns, even on the tick that reaches zero.
        return cutAt(count - 1) + REST - 1;
    }
}
