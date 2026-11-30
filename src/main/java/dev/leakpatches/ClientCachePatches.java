package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Client caches that keep the last screen, entity or level. All run on the render thread, between frames. */
final class ClientCachePatches {
    private static final Reflect.Patch FABRIC = new Reflect.Patch("fabric_rendering_v1", "Fabric render context");
    private static final Reflect.Patch CURRENCY = new Reflect.Patch("lightmanscurrency", "Lightman's Currency inventory buttons");
    private static final Reflect.Patch XAERO = new Reflect.Patch("xaeroworldmap", "Xaero's World Map waypoint worlds");
    private static final Reflect.Patch XAERO_HOVER = new Reflect.Patch("xaeroworldmap", "Xaero's World Map hovered element");
    private static final Reflect.Patch FANCYMENU = new Reflect.Patch("fancymenu", "FancyMenu screen layers");
    private static final Reflect.Patch LIONFISH = new Reflect.Patch("lionfishapi", "lionfishapi model animators");

    private ClientCachePatches() {}

    static void levelChanged(boolean leftWorld) {
        FABRIC.run(ClientCachePatches::fabric);
        CURRENCY.run(ClientCachePatches::currency);
        // Its session survives dimension changes; only drop it when the world is gone.
        if (leftWorld) XAERO.run(ClientCachePatches::xaero);
        XAERO_HOVER.run(ClientCachePatches::xaeroHover);
        FANCYMENU.run(ClientCachePatches::fancyMenu);
        LIONFISH.run(ClientCachePatches::lionfish);
    }

    /** Refilled by prepare()/prepareBlockOutline() every frame. */
    private static void fabric() throws ReflectiveOperationException {
        Field contextField = Reflect.field(LevelRenderer.class, "context");
        Object context = contextField.get(Minecraft.getInstance().levelRenderer);
        Reflect.field(context.getClass(), "entity").set(context, null);
        Reflect.field(context.getClass(), "world").set(context, null);
    }

    /** Null-checked by its only users; set again when an inventory screen opens. */
    private static void currency() throws ReflectiveOperationException {
        String pkg = "io.github.lightman314.lightmanscurrency.client.gui.widget.button.inventory.";
        for (String name : new String[] {"NotificationButton", "EjectionMenuButton", "TeamManagerButton"}) {
            Reflect.field(Reflect.type(pkg + name), "lastButton").set(null, null);
        }
    }

    /** Set again whenever the map is hovered, which precedes every use. */
    private static void xaero() throws ReflectiveOperationException {
        Object support = Reflect.getStatic("xaero.map.mods.SupportMods", "xaeroMinimap");
        if (support == null) return; // minimap not installed
        Reflect.field(support.getClass(), "mouseBlockWaypointWorld").set(support, null);
        Reflect.field(support.getClass(), "rightClickWaypointWorld").set(support, null);
    }

    /** The radar mob or waypoint last hovered on the map; both are nullable and recomputed on every map render. */
    private static void xaeroHover() throws ReflectiveOperationException {
        Object handler = Reflect.getStatic("xaero.map.WorldMap", "mapElementRenderHandler");
        if (handler == null) return; // map not initialized yet
        Reflect.field(handler.getClass(), "workingHovered").set(handler, null);
        Reflect.field(handler.getClass(), "previousHovered").set(handler, null);
    }

    /** Layers live forever and rebuild these lists each time their screen opens. Skip the screen being shown now. */
    private static void fancyMenu() throws ReflectiveOperationException {
        Screen current = Minecraft.getInstance().screen;
        Map<?, ?> layers = (Map<?, ?>) Reflect.getStatic("de.keksuccino.fancymenu.customization.layer.ScreenCustomizationLayerHandler", "LAYERS");
        Class<?> layerType = Reflect.type("de.keksuccino.fancymenu.customization.layer.ScreenCustomizationLayer");
        Field metasField = Reflect.field(layerType, "cachedScreenWidgetMetas");
        Field vanillaField = Reflect.field(layerType, "vanillaWidgetElements");
        Field allField = Reflect.field(layerType, "allElements");
        for (Object layer : new ArrayList<>(layers.values())) {
            List<?> metas = (List<?>) metasField.get(layer);
            if (metas == null || metas.isEmpty()) continue;
            Object meta = metas.get(0);
            if (Reflect.field(meta.getClass(), "screen").get(meta) == current) continue;
            Collection<?> vanilla = (Collection<?>) vanillaField.get(layer);
            Set<Object> stale = Collections.newSetFromMap(new IdentityHashMap<>());
            stale.addAll(vanilla);
            ((Collection<?>) allField.get(layer)).removeIf(stale::contains);
            vanilla.clear();
            metasField.set(layer, new ArrayList<>());
        }
    }

    /** Models (e.g. Cataclysm's) call animator.update(entity) before using it on every render. */
    private static void lionfish() throws ReflectiveOperationException {
        Class<?> animatorType = Reflect.type("com.github.L_Ender.lionfishapi.client.model.Animations.ModelAnimator");
        Field entity = Reflect.field(animatorType, "entity");
        Map<?, ?> renderers = ObfuscationReflectionHelper.getPrivateValue(EntityRenderDispatcher.class,
                Minecraft.getInstance().getEntityRenderDispatcher(), "f_114362_");
        for (Object renderer : renderers.values()) {
            if (!(renderer instanceof RenderLayerParent<?, ?> parent) || parent.getModel() == null) continue;
            Object model = parent.getModel();
            for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() != animatorType || Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object animator = f.get(model);
                    if (animator != null) entity.set(animator, null);
                }
            }
        }
    }
}
