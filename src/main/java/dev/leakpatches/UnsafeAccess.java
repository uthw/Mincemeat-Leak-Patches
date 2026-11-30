package dev.leakpatches;

import java.lang.reflect.Field;
import sun.misc.Unsafe;

@SuppressWarnings({"deprecation", "removal"})
final class UnsafeAccess {
    private static final Unsafe UNSAFE;

    static {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private UnsafeAccess() {}

    static boolean isInitialized(Class<?> c) {
        return !UNSAFE.shouldBeInitialized(c);
    }

    static void setStaticFinal(Field f, Object value) {
        UNSAFE.putObjectVolatile(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), value);
    }
}
