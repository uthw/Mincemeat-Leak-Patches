package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.DoubleSupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Per-render Molang variables are lambdas over the entity being drawn (e.g. Block Factory's Bosses' body rotation
 * queries) and stay in GeckoLib's static variable table afterwards. Reset exactly those on level change; they are set
 * again before the next render. Constants and global queries don't capture an entity and are left alone.
 */
final class MolangPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("geckolib", "GeckoLib Molang variables");
    private static final DoubleSupplier ZERO = () -> 0;

    private MolangPatch() {}

    /** Render thread, between frames. */
    static void clientLevelChanged() {
        PATCH.run(() -> {
            Map<?, ?> variables = (Map<?, ?>) Reflect.getStatic("software.bernie.geckolib.core.molang.MolangParser", "VARIABLES");
            Class<?> lazy = Reflect.type("software.bernie.geckolib.core.molang.LazyVariable");
            Field supplier = Reflect.field(lazy, "valueSupplier");
            for (Object variable : new ArrayList<>(variables.values())) {
                if (lazy.isInstance(variable) && capturesEntity(supplier.get(variable))) supplier.set(variable, ZERO);
            }
        });
    }

    private static boolean capturesEntity(Object lambda) throws IllegalAccessException {
        if (lambda == null) return false;
        for (Field f : lambda.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
            f.setAccessible(true);
            Object captured = f.get(lambda);
            if (captured instanceof Entity || captured instanceof BlockEntity) return true;
        }
        return false;
    }
}
