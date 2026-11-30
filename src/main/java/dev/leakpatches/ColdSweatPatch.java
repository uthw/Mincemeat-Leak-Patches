package dev.leakpatches;

/**
 * Cold Sweat's caches only evict entities that were removed. Its DummyEntity is never added to a level, so it is never
 * removed either, and pins its ServerLevel. The client cache likewise keeps the last LocalPlayer.
 * (The per-modifier chunk cache is handled by ColdSweatBlockTempModifierMixin.)
 */
final class ColdSweatPatch {
    private static final String MANAGER = "com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager";
    private static final Reflect.Patch SERVER = new Reflect.Patch("cold_sweat", "Cold Sweat server caches");
    private static final Reflect.Patch CLIENT = new Reflect.Patch("cold_sweat", "Cold Sweat client caches");

    private ColdSweatPatch() {}

    /** Server thread, after all levels are closed. */
    static void serverStopped() {
        SERVER.run(() -> {
            call("CAP_CACHE", "clearServer");
            call("TEMP_MODIFIER_IMMUNITIES", "clear");
        });
    }

    /** Render thread. Entries for the new level, if any, are simply recomputed. */
    static void clientLevelChanged(boolean anyServerRunning) {
        CLIENT.run(() -> {
            call("CAP_CACHE", "clearClient");
            // Not split by side: an integrated server thread may be using this plain HashMap right now.
            if (!anyServerRunning) call("TEMP_MODIFIER_IMMUNITIES", "clear");
        });
    }

    private static void call(String field, String method) throws ReflectiveOperationException {
        Object cache = Reflect.getStatic(MANAGER, field);
        cache.getClass().getMethod(method).invoke(cache);
    }
}
