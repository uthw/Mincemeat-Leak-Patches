package dev.leakpatches;

/** Clears LighterCitadel's static server/data cache when a server stops. */
final class LighterCitadelPatch {
    private static final Reflect.Patch CACHE = new Reflect.Patch("lightercitadel", "LighterCitadel server data cache");

    private LighterCitadelPatch() {}

    static void serverStopped() {
        CACHE.run(() -> {
            Class<?> cls = Reflect.type("com.misanthropy.lightercitadel.runtime.CitadelDataCache");
            if (!UnsafeAccess.isInitialized(cls)) return;
            cls.getMethod("invalidate").invoke(null);
        });
    }
}
