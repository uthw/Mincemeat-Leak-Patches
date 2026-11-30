package dev.leakpatches;

import java.lang.reflect.Field;
import net.minecraftforge.fml.ModList;

/** Soft access to other mods' internals: a patch that no longer matches logs once and turns itself off. */
final class Reflect {
    private Reflect() {}

    interface Action {
        void run() throws Throwable;
    }

    /** One patch. Skipped when its mod is absent; disabled after the first failure. */
    static final class Patch {
        private final String name;
        private final String modId;
        private volatile boolean disabled;

        Patch(String modId, String name) {
            this.modId = modId;
            this.name = name;
        }

        void run(Action action) {
            if (disabled || !ModList.get().isLoaded(modId)) return;
            try {
                action.run();
            } catch (Throwable t) {
                disabled = true;
                LeakPatches.LOGGER.warn("Patch '{}' does not match the installed version of {} and was disabled", name, modId, t);
            }
        }
    }

    static Class<?> type(String name) throws ClassNotFoundException {
        // initialize = false: never run another mod's static initializer just to look at it.
        return Class.forName(name, false, Reflect.class.getClassLoader());
    }

    static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    static Field inheritedField(Class<?> owner, String name) throws NoSuchFieldException {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try {
                return field(c, name);
            } catch (NoSuchFieldException ignored) {
                // look in the superclass
            }
        }
        throw new NoSuchFieldException(owner.getName() + "." + name);
    }

    static Object getStatic(String owner, String name) throws ReflectiveOperationException {
        return field(type(owner), name).get(null);
    }
}
