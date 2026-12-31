package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Fixes Sophisticated Storage in Motion's {@code MovingStorageItemRenderer} leak: the singleton
 * item renderers lazily attached to {@code ModItems.STORAGE_BOAT} and {@code ModItems.STORAGE_MINECART}
 * cache a dummy entity in {@code movingStorage} created with the first {@code mc.level} and never
 * replace or clear it, pinning the entire old {@code ClientLevel} across world switches.
 */
public final class MovingStorageItemRendererPatch {
    private static final String RENDERER_CLASS =
            "net.p3pp3rf1y.sophisticatedstorageinmotion.client.MovingStorageItemRenderer";
    private static final Reflect.Patch PATCH =
            new Reflect.Patch("sophisticatedstorageinmotion", "MovingStorageItemRenderer entity cache");
    private static final Set<Object> RENDERERS = WeakIdentitySet.create();
    private static volatile Field movingStorageField;

    private MovingStorageItemRendererPatch() {}

    /** Called by ASM-patched {@code MovingStorageItemRenderer.getMovingStorage(Minecraft)}. */
    public static boolean needsRecreate(Object renderer, Entity movingStorage, Minecraft mc) {
        if (renderer != null) RENDERERS.add(renderer);
        return movingStorage == null || movingStorage.level() != mc.level;
    }

    /** Render thread, when the client level changes or disconnects. */
    static void clientLevelChanged() {
        PATCH.run(() -> {
            Field field = movingStorageField;
            if (field == null) {
                Class<?> cls = Class.forName(RENDERER_CLASS, false, MovingStorageItemRendererPatch.class.getClassLoader());
                if (!UnsafeAccess.isInitialized(cls)) return;
                field = Reflect.field(cls, "movingStorage");
                movingStorageField = field;
            }
            for (Object renderer : RENDERERS) {
                field.set(renderer, null);
            }
        });
    }
}
