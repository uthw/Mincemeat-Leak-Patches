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
    private static final Reflect.Patch CHAMELEON = new Reflect.Patch("cold_sweat", "Cold Sweat ChameleonModel entity");
    private static final Reflect.Patch CRAFTING_TWEAKS = new Reflect.Patch("craftingtweaks", "CraftingTweaks unpleasantButton");
    private static final Reflect.Patch SOPH_CORE = new Reflect.Patch("sophisticatedcore", "Sophisticated Core LinkerCraftingDiagnostics");
    private static final Reflect.Patch BLUE_SKIES = new Reflect.Patch("blue_skies", "Blue Skies lastRidden");
    private static final Reflect.Patch JADE_CREATE = new Reflect.Patch("jadeaddons", "Jade Create ContraptionExactBlockProvider cache");
    private static final Reflect.Patch PNC_ARMOR = new Reflect.Patch("pneumaticcraft", "PneumaticCraft client armor handlers");
    private static final Reflect.Patch NEA_PET_SCAN = new Reflect.Patch("collections_of_optimizations", "CoO MixinNeaPetAnimation cache");
    private static final Reflect.Patch STATIC_LEVEL_REFS = new Reflect.Patch("leakpatches", "Stale client level/player refs");

    private static final String[][] DISCONNECT_STATIC_NULLS = {
            {"com.macatmovie.livingwind.client.WindAudioManager", "previousLevel"},
            {"com.macatmovie.livingwind.client.WindStreakSpawner", "previousLevel"},
            {"com.macatmovie.livingwind.client.WindLeafSpawner", "previousLevel"},
            {"com.macatmovie.livingwind.client.ParticleWaterProtection", "currentLevel"},
            {"com.macatmovie.livingwind.client.WindShelter", "currentLevel"},
            {"com.macatmovie.livingwind.client.shader.LivingWindEuphoriaUniforms", "cloudLevel"},
            {"nx.pingwheel.common.core.GameContext", "lastWorld"},
            {"com.duffopuffo.weatherglass.client.FogBlur", "lastLevel"},
            {"com.duffopuffo.weatherglass.client.GlassBlocks", "checkedLevel"},
            {"com.duffopuffo.weatherglass.client.DustBrush", "lastLevel"},
            {"com.duffopuffo.weatherglass.client.FilmSprites", "frostLevel"},
            {"com.duffopuffo.weatherglass.client.PlainGlass", "currentLevel"},
            {"com.duffopuffo.weatherglass.client.FogRuns", "lastLevel"},
            {"com.github.alexmodguy.alexscaves.client.ClientProxy", "lastBossLevel"},
            {"com.euphoriapatches.euphoria_patcher.integration.iris.DimensionShaderRefresh", "lastLevel"},
            {"com.lion.graveyard.entities.animation.AnimationPreviewClient", "lastWorld"},
            {"com.misanthropy.collections_of_optimizations.core.SpreadEntityTicks", "owner"},
            {"com.misanthropy.collections_of_optimizations.core.SpreadBlockEntityTicks", "owner"},
            {"com.gitlab.cdagaming.craftpresence.CraftPresence", "player"},
    };

    private ClientCachePatches() {}

    static void levelChanged(boolean leftWorld) {
        FABRIC.run(ClientCachePatches::fabric);
        CURRENCY.run(ClientCachePatches::currency);
        // Its session survives dimension changes; only drop it when the world is gone.
        if (leftWorld) XAERO.run(ClientCachePatches::xaero);
        XAERO_HOVER.run(ClientCachePatches::xaeroHover);
        FANCYMENU.run(ClientCachePatches::fancyMenu);
        LIONFISH.run(ClientCachePatches::lionfish);
        CHAMELEON.run(ClientCachePatches::chameleon);
        SOPH_CORE.run(ClientCachePatches::sophisticatedCore);
        BLUE_SKIES.run(ClientCachePatches::blueSkies);
        JADE_CREATE.run(ClientCachePatches::jadeCreate);
        NEA_PET_SCAN.run(ClientCachePatches::neaPetScan);
        if (leftWorld) {
            CRAFTING_TWEAKS.run(ClientCachePatches::craftingTweaks);
            PNC_ARMOR.run(ClientCachePatches::pneumaticCraft);
            STATIC_LEVEL_REFS.run(ClientCachePatches::clearStaticRefsOnDisconnect);
            PetrolparkJeiPatch.clearStaticRefs();
        }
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

    /** ChameleonModel stores the last rendered Chameleon entity, pinning the whole stale ClientLevel. */
    private static void chameleon() throws ReflectiveOperationException {
        Class<?> modelCls = Reflect.type("com.momosoftworks.coldsweat.client.renderer.model.entity.ChameleonModel");
        if (!UnsafeAccess.isInitialized(modelCls)) return;
        Field field = Reflect.field(modelCls, "chameleon");
        Map<?, ?> renderers = ObfuscationReflectionHelper.getPrivateValue(EntityRenderDispatcher.class,
                Minecraft.getInstance().getEntityRenderDispatcher(), "f_114362_");
        for (Object renderer : renderers.values()) {
            if (!(renderer instanceof RenderLayerParent<?, ?> parent)) continue;
            Object model = parent.getModel();
            if (model != null && modelCls.isInstance(model)) {
                field.set(model, null);
            }
        }
    }

    /** CraftingTweaks' static unpleasantButton captures the last open Inventory/Furnace screen and LocalPlayer. */
    private static void craftingTweaks() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type("net.blay09.mods.craftingtweaks.client.CraftingTweaksClient");
        if (!UnsafeAccess.isInitialized(cls)) return;
        Reflect.field(cls, "unpleasantButton").set(null, null);
    }

    /** Sophisticated Core keeps the last requested container menu statically, pinning LocalPlayer and ClientLevel. */
    private static void sophisticatedCore() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type("net.p3pp3rf1y.sophisticatedcore.client.LinkerCraftingDiagnostics");
        if (!UnsafeAccess.isInitialized(cls)) return;
        Reflect.field(cls, "lastRequestedMenu").set(null, null);
        Reflect.field(cls, "lastRequestedContainerId").setInt(null, -1);
        Object diag = Reflect.field(cls, "DIAGNOSTICS").get(null);
        if (diag instanceof Map<?, ?> map) {
            map.clear();
        }
    }

    /** Blue Skies stores the last ridden entity in a static field on ClientPacketListener. */
    private static void blueSkies() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type("net.minecraft.client.multiplayer.ClientPacketListener");
        try {
            Field f = cls.getDeclaredField("blue_skies$lastRidden");
            f.setAccessible(true);
            f.set(null, null);
        } catch (NoSuchFieldException ignored) {
        }
    }

    /** Guava WeakAccessEntry keeps keys strongly referenced in its accessQueue until invalidated/cleaned. */
    private static void jadeCreate() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type("snownee.jade.addon.create.ContraptionExactBlockProvider");
        if (!UnsafeAccess.isInitialized(cls)) return;
        Object instance = Reflect.field(cls, "INSTANCE").get(null);
        if (instance == null) return;
        Object cache = Reflect.field(cls, "accessorCache").get(instance);
        if (cache instanceof com.google.common.cache.Cache<?, ?> guavaCache) {
            guavaCache.invalidateAll();
        } else if (cache != null) {
            cache.getClass().getMethod("invalidateAll").invoke(cache);
        }
    }

    /** CoO's MixinNeaPetAnimation caches the scanned Entity (LocalPlayer) and hit result on PetAnimation. */
    private static void neaPetScan() throws ReflectiveOperationException {
        Class<?> loaderCls = Reflect.type("dev.tr7zw.notenoughanimations.NEAnimationsLoader");
        if (!UnsafeAccess.isInitialized(loaderCls)) return;
        Object loader = Reflect.field(loaderCls, "INSTANCE").get(null);
        if (loader == null) return;
        Object provider = Reflect.field(loaderCls, "animationProvider").get(loader);
        if (provider == null) return;
        Class<?> petCls = Reflect.type("dev.tr7zw.notenoughanimations.animations.hands.PetAnimation");
        if (!UnsafeAccess.isInitialized(petCls)) return;
        Field ownerField;
        try {
            ownerField = Reflect.field(petCls, "coo$petScanOwner");
        } catch (NoSuchFieldException ignored) {
            return;
        }
        Field resultField = Reflect.field(petCls, "coo$petScanResult");
        Field tickField = Reflect.field(petCls, "coo$petScanTick");
        for (String setName : new String[] {"basicAnimations", "enabledBasicAnimations"}) {
            Object raw = Reflect.field(provider.getClass(), setName).get(provider);
            if (!(raw instanceof Iterable<?> animations)) continue;
            for (Object anim : animations) {
                if (petCls.isInstance(anim)) {
                    ownerField.set(anim, null);
                    resultField.set(anim, null);
                    tickField.setInt(anim, -1);
                }
            }
        }
    }

    /** Clears PneumaticCraft's cached client-side RemotePlayer/LocalPlayer handlers on disconnect. */
    private static void pneumaticCraft() throws ReflectiveOperationException {
        Class<?> cls = Reflect.type("me.desht.pneumaticcraft.common.pneumatic_armor.CommonArmorHandler");
        if (!UnsafeAccess.isInitialized(cls)) return;
        Object clientHandler = Reflect.field(cls, "clientHandler").get(null);
        if (clientHandler == null) return;
        Object map = Reflect.field(cls, "playerHandlers").get(clientHandler);
        if (map instanceof Map<?, ?> handlers) {
            handlers.clear();
        }
    }

    /** Clears static ClientLevel/LocalPlayer/ClientPacketListener holders from various mods on disconnect. */
    private static void clearStaticRefsOnDisconnect() {
        for (String[] entry : DISCONNECT_STATIC_NULLS) {
            try {
                Class<?> cls = Class.forName(entry[0], false, ClientCachePatches.class.getClassLoader());
                if (!UnsafeAccess.isInitialized(cls)) continue;
                Field f = cls.getDeclaredField(entry[1]);
                f.setAccessible(true);
                f.set(null, null);
            } catch (Throwable ignored) {
            }
        }
        try {
            Class<?> cpCls = Class.forName("com.gitlab.cdagaming.craftpresence.CraftPresence", false, ClientCachePatches.class.getClassLoader());
            if (UnsafeAccess.isInitialized(cpCls)) {
                Field serverField = cpCls.getDeclaredField("SERVER");
                serverField.setAccessible(true);
                Object server = serverField.get(null);
                if (server != null) {
                    Field connField = server.getClass().getDeclaredField("currentConnection");
                    connField.setAccessible(true);
                    connField.set(server, null);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> xmCore = Class.forName("xaero.minimap.XaeroMinimapCore", false, ClientCachePatches.class.getClassLoader());
            if (UnsafeAccess.isInitialized(xmCore)) {
                Field sessionField = xmCore.getDeclaredField("currentSession");
                sessionField.setAccessible(true);
                Object session = sessionField.get(null);
                if (session != null) {
                    clearXaeroSessionRefs(session);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void clearXaeroSessionRefs(Object session) {
        try {
            Object wm = session.getClass().getMethod("getWaypointsManager").invoke(session);
            if (wm == null) return;
            try {
                Object wsu = Reflect.field(wm.getClass(), "worldStateUpdater").get(wm);
                if (wsu != null) Reflect.field(wsu.getClass(), "connection").set(wsu, null);
            } catch (Throwable ignored) {}
            try {
                Object proc = Reflect.field(wm.getClass(), "processor").get(wm);
                if (proc != null) {
                    Object writer = Reflect.field(proc.getClass(), "minimapWriter").get(proc);
                    if (writer != null) Reflect.inheritedField(writer.getClass(), "prevWorld").set(writer, null);
                    Object rsu = Reflect.field(proc.getClass(), "radarStateUpdater").get(proc);
                    if (rsu != null) Reflect.field(rsu.getClass(), "lastRenderEntity").set(rsu, null);
                }
            } catch (Throwable ignored) {}
            try {
                Object ws = Reflect.field(wm.getClass(), "waypointSession").get(wm);
                if (ws != null) {
                    Object dh = Reflect.field(ws.getClass(), "destinationHandler").get(ws);
                    if (dh != null) Reflect.field(dh.getClass(), "renderEntity").set(dh, null);
                }
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {
        }
    }
}
