package dev.leakpatches.mixin;

import dev.leakpatches.LeakPatches;
import java.lang.reflect.Field;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DH calls {@code ChunkyAccessor.bindOnGenerationProgressEvent()} -> {@code ChunkyProvider.get()}
 * inside {@code SharedApi.applyChunkUpdate} before {@code ServerStartingEvent} (and after
 * {@code ServerStoppingEvent}), when Chunky has not registered (or has already unregistered) its
 * {@code ChunkyProvider} instance, throwing {@code IllegalStateException: Chunky is not loaded.}
 * and crashing world load or chunk saving. It also marks {@code listenerBound = true} once for the
 * entire JVM lifetime, missing new Chunky instances on subsequent world loads.
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.wrapperInterfaces.modAccessor.AbstractChunkyAccessor", remap = false)
public abstract class DhAbstractChunkyAccessorMixin {
    @Unique
    private static final Field LEAKPATCHES_CHUNKY_INSTANCE = leakpatches$resolveChunkyInstanceField();

    @Shadow(remap = false)
    private boolean listenerBound;

    @Shadow(remap = false)
    protected abstract void bindOnGenerationProgressEvent();

    @Unique
    private volatile Object leakpatches$boundChunky;

    @Unique
    private static Field leakpatches$resolveChunkyInstanceField() {
        try {
            Class<?> provider = Class.forName(
                    "org.popcraft.chunky.ChunkyProvider",
                    false,
                    DhAbstractChunkyAccessorMixin.class.getClassLoader());
            Field field = provider.getDeclaredField("instance");
            field.setAccessible(true);
            return field;
        } catch (Throwable t) {
            LeakPatches.LOGGER.warn("Could not resolve ChunkyProvider.instance; falling back to guarded bind", t);
            return null;
        }
    }

    @Unique
    private static Object leakpatches$currentChunkyInstance() {
        if (LEAKPATCHES_CHUNKY_INSTANCE == null) {
            return null;
        }
        try {
            return LEAKPATCHES_CHUNKY_INSTANCE.get(null);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    @Unique
    private static boolean leakpatches$isChunkyNotLoaded(IllegalStateException e) {
        String message = e.getMessage();
        return message != null && message.contains("Chunky is not loaded");
    }

    @Unique
    private boolean leakpatches$needsBind(Object currentChunky) {
        if (LEAKPATCHES_CHUNKY_INSTANCE != null) {
            return currentChunky != null && currentChunky != this.leakpatches$boundChunky;
        }
        return !this.listenerBound;
    }

    @Inject(method = "tryRunFirstTimeSetup", at = @At("HEAD"), cancellable = true, remap = false)
    private void leakpatches$bindOnlyWhenChunkyLoaded(CallbackInfo ci) {
        ci.cancel();

        Object currentChunky = leakpatches$currentChunkyInstance();
        if (!leakpatches$needsBind(currentChunky)) {
            return;
        }

        synchronized (this) {
            currentChunky = leakpatches$currentChunkyInstance();
            if (!leakpatches$needsBind(currentChunky)) {
                return;
            }

            this.listenerBound = true;
            try {
                this.bindOnGenerationProgressEvent();
                this.leakpatches$boundChunky = currentChunky;
            } catch (IllegalStateException e) {
                if (leakpatches$isChunkyNotLoaded(e)) {
                    this.listenerBound = false;
                    this.leakpatches$boundChunky = null;
                    return;
                }
                this.listenerBound = false;
                throw e;
            }
        }
    }
}
