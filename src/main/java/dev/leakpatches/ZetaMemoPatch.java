package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Collections of Optimizations remembers the last event per Zeta wrapper per thread, which pins whatever that event
 * points to (players, screens, levels, Supplementaries' BlockTestLevel). Must run on the thread being cleared: the slots
 * are thread-local, so this cannot race with a lookup, and a cleared slot is just a cache miss.
 */
final class ZetaMemoPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("collections_of_optimizations", "Zeta wrapper memo");
    private static final String OWNER = "com.misanthropy.collections_of_optimizations.core.ZetaWrapperMemo";

    private ZetaMemoPatch() {}

    static void clearCurrentThread() {
        PATCH.run(() -> {
            Class<?> owner = Reflect.type(OWNER);
            List<Object> memos;
            synchronized (owner) { // memoise() is static synchronized
                memos = new ArrayList<>(((Map<?, ?>) Reflect.getStatic(OWNER, "MEMOS")).values());
            }
            if (memos.isEmpty()) return;
            Field slot = Reflect.field(memos.get(0).getClass(), "slot");
            for (Object memo : memos) {
                Object[] cache = (Object[]) ((ThreadLocal<?>) slot.get(memo)).get();
                cache[0] = null;
                cache[1] = null;
            }
        });
    }
}
