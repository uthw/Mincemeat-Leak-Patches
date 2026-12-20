package dev.leakpatches;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks live Alex's Caves {@code AbstractMovingBlockEntity} instances so
 * {@code MagnetUtil.getMovingBlockCollisions} skips its level-wide entity query when none exist,
 * and avoids building an {@code ImmutableList} in {@code EntityMixin.ac_collide} when one side is empty.
 */
public final class AlexsCavesPatch {
    private static final AtomicInteger ACTIVE_MOVING_BLOCKS = new AtomicInteger();

    private AlexsCavesPatch() {}

    public static void movingBlockAdded() {
        ACTIVE_MOVING_BLOCKS.incrementAndGet();
    }

    public static void movingBlockRemoved() {
        int val;
        do {
            val = ACTIVE_MOVING_BLOCKS.get();
            if (val <= 0) return;
        } while (!ACTIVE_MOVING_BLOCKS.compareAndSet(val, val - 1));
    }

    public static boolean hasActiveMovingBlocks() {
        return ACTIVE_MOVING_BLOCKS.get() > 0;
    }

    public static <T> List<T> combineCollisions(List<T> a, List<T> b) {
        if (b.isEmpty()) return a;
        if (a.isEmpty()) return b;
        return ImmutableList.<T>builderWithExpectedSize(a.size() + b.size())
                .addAll(a)
                .addAll(b)
                .build();
    }
}
