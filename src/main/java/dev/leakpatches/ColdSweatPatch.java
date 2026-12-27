package dev.leakpatches;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Cold Sweat's caches only evict entities that were removed. Its DummyEntity is never added to a level, so it is never
 * removed either, and pins its ServerLevel. The client cache likewise keeps the last LocalPlayer.
 * (The per-modifier chunk cache is handled by ColdSweatBlockTempModifierMixin.)
 *
 * <p>Also guards Cold Sweat's {@code ServerLevel.onBlockStateChange} hook ({@code MixinBlockUpdate$Server}):
 * Cold Sweat posts a {@code BlockStateChangedEvent} via {@code server.execute(...)} for every block change
 * in the dimension even though only loaded {@code HearthBlockEntity} instances listen to it.
 */
public final class ColdSweatPatch {
    private static final String MANAGER = "com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager";
    private static final String SHEARABLE_FUR = "com.momosoftworks.coldsweat.common.capability.handler.ShearableFurManager";
    private static final String ANIMATION_MANAGER = "com.momosoftworks.coldsweat.client.renderer.animation.AnimationManager";
    private static final Reflect.Patch SERVER = new Reflect.Patch("cold_sweat", "Cold Sweat server caches");
    private static final Reflect.Patch CLIENT = new Reflect.Patch("cold_sweat", "Cold Sweat client caches");
    private static final Reflect.Patch SHEARABLE_SERVER = new Reflect.Patch("cold_sweat", "Cold Sweat ShearableFurManager server cache");
    private static final Reflect.Patch SHEARABLE_CLIENT = new Reflect.Patch("cold_sweat", "Cold Sweat ShearableFurManager client cache");
    private static final Reflect.Patch ANIMATIONS = new Reflect.Patch("cold_sweat", "Cold Sweat AnimationManager maps");
    private static final Reflect.Patch FOOD_PLAYER = new Reflect.Patch("cold_sweat", "Cold Sweat FoodData.STORED_PLAYER");

    private static final Map<Level, CopyOnWriteArrayList<BlockEntity>> HEARTHS_BY_LEVEL = new ConcurrentHashMap<>();
    private static volatile boolean anyServerHearth = false;
    private static volatile boolean hearthGuardDisabled = false;
    private static final MethodHandle HEARTH_MAX_RANGE;

    static {
        MethodHandle handle = null;
        try {
            Class<?> hearthClass = Class.forName(
                    "com.momosoftworks.coldsweat.common.blockentity.HearthBlockEntity",
                    false,
                    ColdSweatPatch.class.getClassLoader());
            handle = MethodHandles.publicLookup()
                    .findVirtual(hearthClass, "getMaxRange", MethodType.methodType(int.class))
                    .asType(MethodType.methodType(int.class, Object.class));
        } catch (Throwable ignored) {
            // Cold Sweat absent or changed: fall back safely in shouldDispatchBlockUpdate.
        }
        HEARTH_MAX_RANGE = handle;
    }

    private ColdSweatPatch() {}

    public static boolean trackHearth(Object hearthObj) {
        if (!(hearthObj instanceof BlockEntity be)) return false;
        Level level = be.getLevel();
        if (!(level instanceof ServerLevel) || be.isRemoved()) return false;
        CopyOnWriteArrayList<BlockEntity> list = HEARTHS_BY_LEVEL.computeIfAbsent(level, k -> new CopyOnWriteArrayList<>());
        if (!list.contains(be)) {
            list.add(be);
            anyServerHearth = true;
        }
        return true;
    }

    public static void untrackHearth(Object hearthObj) {
        if (!(hearthObj instanceof BlockEntity be)) return;
        Level level = be.getLevel();
        if (level != null) {
            CopyOnWriteArrayList<BlockEntity> list = HEARTHS_BY_LEVEL.get(level);
            if (list != null && list.remove(be) && list.isEmpty()) {
                HEARTHS_BY_LEVEL.remove(level, list);
            }
        } else {
            for (Map.Entry<Level, CopyOnWriteArrayList<BlockEntity>> entry : HEARTHS_BY_LEVEL.entrySet()) {
                CopyOnWriteArrayList<BlockEntity> list = entry.getValue();
                if (list.remove(be) && list.isEmpty()) {
                    HEARTHS_BY_LEVEL.remove(entry.getKey(), list);
                }
            }
        }
        anyServerHearth = !HEARTHS_BY_LEVEL.isEmpty();
    }

    public static void chunkUnloaded(ServerLevel level, ChunkPos chunkPos) {
        if (!anyServerHearth) return;
        CopyOnWriteArrayList<BlockEntity> list = HEARTHS_BY_LEVEL.get(level);
        if (list == null || list.isEmpty()) return;
        boolean changed = false;
        for (BlockEntity be : list) {
            BlockPos hp = be.getBlockPos();
            if (be.isRemoved() || be.getLevel() != level
                    || ((hp.getX() >> 4) == chunkPos.x && (hp.getZ() >> 4) == chunkPos.z)) {
                if (list.remove(be)) changed = true;
            }
        }
        if (changed) {
            if (list.isEmpty()) HEARTHS_BY_LEVEL.remove(level, list);
            anyServerHearth = !HEARTHS_BY_LEVEL.isEmpty();
        }
    }

    public static boolean shouldDispatchBlockUpdate(ServerLevel level, BlockPos pos) {
        if (hearthGuardDisabled) return true;
        if (!anyServerHearth) return false;
        CopyOnWriteArrayList<BlockEntity> list = HEARTHS_BY_LEVEL.get(level);
        if (list == null || list.isEmpty()) return false;
        if (HEARTH_MAX_RANGE == null) {
            hearthGuardDisabled = true;
            return true;
        }
        for (BlockEntity be : list) {
            if (be.isRemoved() || be.getLevel() != level) {
                if (list.remove(be) && list.isEmpty()) {
                    HEARTHS_BY_LEVEL.remove(level, list);
                    anyServerHearth = !HEARTHS_BY_LEVEL.isEmpty();
                }
                continue;
            }
            try {
                int maxRange = (int) HEARTH_MAX_RANGE.invokeExact((Object) be) + 2;
                BlockPos hp = be.getBlockPos();
                if (Math.abs(pos.getX() - hp.getX()) <= maxRange && Math.abs(pos.getZ() - hp.getZ()) <= maxRange) {
                    return true;
                }
            } catch (Throwable t) {
                hearthGuardDisabled = true;
                LeakPatches.LOGGER.warn("Disabling Cold Sweat block update hearth guard: {}", t.toString());
                return true;
            }
        }
        return false;
    }

    /** Server thread, after all levels are closed. */
    static void serverStopped() {
        HEARTHS_BY_LEVEL.clear();
        anyServerHearth = false;
        SERVER.run(() -> {
            call("CAP_CACHE", "clearServer");
            call("TEMP_MODIFIER_IMMUNITIES", "clear");
        });
        SHEARABLE_SERVER.run(() -> callIfInitialized(SHEARABLE_FUR, "CAP_CACHE", "clearServer"));
        clearStoredFoodPlayer();
    }

    /** Render thread. Entries for the new level, if any, are simply recomputed. */
    static void clientLevelChanged(boolean anyServerRunning) {
        CLIENT.run(() -> {
            call("CAP_CACHE", "clearClient");
            // Not split by side: an integrated server thread may be using this plain HashMap right now.
            if (!anyServerRunning) call("TEMP_MODIFIER_IMMUNITIES", "clear");
        });
        SHEARABLE_CLIENT.run(() -> callIfInitialized(SHEARABLE_FUR, "CAP_CACHE", "clearClient"));
        ANIMATIONS.run(ColdSweatPatch::clearAnimationMaps);
        if (!anyServerRunning) clearStoredFoodPlayer();
    }

    private static void clearAnimationMaps() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type(ANIMATION_MANAGER);
        if (!UnsafeAccess.isInitialized(cls)) return;
        for (String name : new String[] {"ANIMATION_TIMERS", "ANIMATION_STATES"}) {
            Object map = Reflect.field(cls, name).get(null);
            if (map instanceof Map<?, ?> m) {
                m.clear();
            }
        }
    }

    private static void callIfInitialized(String owner, String field, String method) throws ReflectiveOperationException {
        Class<?> cls = Reflect.type(owner);
        if (!UnsafeAccess.isInitialized(cls)) return;
        Object cache = Reflect.field(cls, field).get(null);
        if (cache != null) {
            cache.getClass().getMethod(method).invoke(cache);
        }
    }

    /**
     * Cold Sweat's {@code MixinLimitFoodRegen} assigns {@code FoodData.STORED_PLAYER} at HEAD of
     * {@code FoodData.tick(Player)} and never clears it, pinning the last player (and integrated server).
     */
    private static void clearStoredFoodPlayer() {
        FOOD_PLAYER.run(() -> {
            Reflect.field(net.minecraft.world.food.FoodData.class, "STORED_PLAYER").set(null, null);
        });
    }

    private static void call(String field, String method) throws ReflectiveOperationException {
        Object cache = Reflect.getStatic(MANAGER, field);
        cache.getClass().getMethod(method).invoke(cache);
    }
}
