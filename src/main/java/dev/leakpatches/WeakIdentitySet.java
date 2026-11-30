package dev.leakpatches;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.Set;

public final class WeakIdentitySet {
    private WeakIdentitySet() {}

    /** Thread-safe; compares by identity; does not keep its members alive. */
    public static Set<Object> create() {
        return Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    }
}
