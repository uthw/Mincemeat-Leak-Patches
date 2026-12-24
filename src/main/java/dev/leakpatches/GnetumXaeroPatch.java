package dev.leakpatches;

import java.lang.reflect.Field;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Prevents Xaero's {@code ImprovedFramebuffer.detectOptifineFBOs()} from mistaking Gnetum's HUD
 * framebuffer for OptiFine's main shader FBO and permanently pinning {@code forcedMainFBO} to it.
 */
public final class GnetumXaeroPatch {
    private static final Logger LOGGER = LoggerFactory.getLogger("leakpatches");
    private static volatile boolean initialized;
    private static volatile Field gnetumRenderingField;

    private GnetumXaeroPatch() {}

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> gnetum = Class.forName("me.decce.gnetum.Gnetum");
            Field f = gnetum.getField("rendering");
            f.setAccessible(true);
            gnetumRenderingField = f;
        } catch (Throwable t) {
            LOGGER.warn("Could not resolve Gnetum.rendering field", t);
        }
    }

    public static boolean isGnetumRendering() {
        init();
        Field f = gnetumRenderingField;
        if (f != null) {
            try {
                return f.getBoolean(null);
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }
}
