package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;

/** (The per-level progress threads are handled by DhAbstractLodRequestStateMixin.) */
public final class DistantHorizonsPatch {
    private static final long MAX_DEBOUNCE_PARK_NANOS = 5_000_000L;
    private static final String MOD = "distanthorizons";
    private static final Reflect.Patch GENERATORS = new Reflect.Patch(MOD, "DH world generators");
    private static final Reflect.Patch WAITING = new Reflect.Patch(MOD, "DH waiting chunks");
    private static final Reflect.Patch EVENTS = new Reflect.Patch(MOD, "DH render event params");

    /** Class, static event param, and the field in it that leads to the level. */
    private static final String[][] EVENT_PARAMS = {
            {"com.seibel.distanthorizons.common.render.openGl.generic.GlGenericObjectRenderer", "EVENT_PARAM", "clientLevelWrapper"},
            {"com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_forge", "BEFORE_BUFFER_RENDER_EVENT_PARAM", "clientLevelWrapper"},
            {"com.seibel.distanthorizons.core.render.renderer.FogRenderParamFactory", "EVENT_PARAM", "renderParam"},
    };

    private DistantHorizonsPatch() {}

    /**
     * Generators are bound per level and never unbound. They also own the ChunkSaveIgnoreTimers, whose threads exit by
     * themselves once unreachable. DH closes its world on ServerStopping, so nothing uses these any more.
     */
    static void serverStopped() {
        GENERATORS.run(() -> {
            Object injector = Reflect.getStatic("com.seibel.distanthorizons.coreapi.DependencyInjection.WorldGeneratorInjector", "INSTANCE");
            injector.getClass().getMethod("clear").invoke(injector);
        });
    }

    /** DH only drains this map from its multiplayer world; in singleplayer (and on LAN hosts) entries stay forever. */
    static void discardWaitingChunks() {
        WAITING.run(() -> {
            Object api = Reflect.getStatic("com.seibel.distanthorizons.core.api.internal.ClientApi", "INSTANCE");
            Map<?, ?> waiting = (Map<?, ?>) Reflect.field(api.getClass(), "waitingChunkByClientLevelAndPos").get(api);
            waiting.clear();
        });
    }

    /** Render thread. These reusable objects keep the last rendered level; DH refills them before every use. */
    static void clearRenderEvents() {
        EVENTS.run(() -> {
            for (String[] entry : EVENT_PARAMS) {
                Class<?> owner = Reflect.type(entry[0]);
                Field f = Reflect.field(owner, entry[1]);
                if (!UnsafeAccess.isInitialized(owner)) continue;
                Object param = f.get(null);
                if (param != null) Reflect.inheritedField(param.getClass(), entry[2]).set(param, null);
            }
        });
    }

    /**
     * Prevents {@code ChunkUpdateQueueManager.runQueueingLoop} from busy-spinning millions of times
     * per second while chunks sit in the 250ms debounce window (which allocates ~198 MB/s of
     * {@code ConcurrentHashMap$Node} and burns ~0.5 CPU cores).
     */
    public static void parkForDebounce(long elapsedNanos, long debounceNanos) {
        long remaining = debounceNanos - elapsedNanos;
        long parkNanos = remaining > 0L ? Math.min(remaining, MAX_DEBOUNCE_PARK_NANOS) : 1_000_000L;
        LockSupport.parkNanos(parkNanos);
    }

    public static void parkShort() {
        LockSupport.parkNanos(MAX_DEBOUNCE_PARK_NANOS);
    }
}
