package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * GeoEntityRenderer drops its entity after every render, but renderers that bypass that cleanup (Block Factory's Bosses'
 * IceSpikeRenderer) keep the last one drawn, and with it the whole client level. Do the same reset on level change.
 * Client only. (The server-side half of this leak is handled by GeckoLibNetworkMixin.)
 */
final class GeckoLibRendererPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("geckolib", "GeckoLib entity renderers");

    private GeckoLibRendererPatch() {}

    /** Render thread, between frames. */
    static void clientLevelChanged() {
        PATCH.run(() -> {
            Class<?> geoRenderer = Reflect.type("software.bernie.geckolib.renderer.GeoEntityRenderer");
            Field animatable = Reflect.field(geoRenderer, "animatable");
            Map<?, ?> renderers = ObfuscationReflectionHelper.getPrivateValue(EntityRenderDispatcher.class,
                    Minecraft.getInstance().getEntityRenderDispatcher(), "f_114362_");
            for (Object renderer : renderers.values()) {
                if (geoRenderer.isInstance(renderer)) animatable.set(renderer, null);
            }
        });
    }
}
