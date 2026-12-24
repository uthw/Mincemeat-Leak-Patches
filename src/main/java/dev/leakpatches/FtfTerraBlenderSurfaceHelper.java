package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.level.levelgen.SurfaceRules;

/**
 * Injects TerraBlender's modded overworld surface rules (e.g. {@code biomeswevegone}, including
 * {@code biomeswevegone:windswept_desert}) into FreeTerraForged's overworld surface system.
 *
 * <p>TerraBlender's {@code LevelUtils.shouldApplyToBiomeSource} only matches
 * {@code MultiNoiseBiomeSource}, so it skips FreeTerraForged's overworld entirely and never calls
 * {@code setRegionType(RegionType.OVERWORLD)} on overworld {@code NoiseGeneratorSettings}.
 * Wrapping {@code FastStrataSequenceRule.Source.base()} with TerraBlender's own
 * {@code NamespacedSurfaceRuleSource} (containing all non-{@code minecraft} namespaces) preserves
 * FreeTerraForged's own overworld rules, underground fast-path, and {@code StrataRule} for vanilla
 * biomes while restoring every modded namespace's TerraBlender surface rules.
 */
public final class FtfTerraBlenderSurfaceHelper {
    private static final String MOD = "terrablender";
    private static final Reflect.Patch PATCH = new Reflect.Patch(MOD, "FTF TerraBlender surface rules");
    private static final IdentityHashMap<SurfaceRules.RuleSource, SurfaceRules.RuleSource> CACHE =
            new IdentityHashMap<>();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private FtfTerraBlenderSurfaceHelper() {}

    public static SurfaceRules.RuleSource wrapOptimized(SurfaceRules.RuleSource root) {
        if (root == null) {
            return null;
        }
        if (!"etcodehome.freeterraforged.world.worldgen.surface.rule.FastStrataSequenceRule$Source"
                .equals(root.getClass().getName())) {
            return root;
        }
        synchronized (CACHE) {
            SurfaceRules.RuleSource cached = CACHE.get(root);
            if (cached != null) {
                return cached;
            }
        }
        SurfaceRules.RuleSource[] out = new SurfaceRules.RuleSource[] { root };
        PATCH.run(() -> {
            Map<String, SurfaceRules.RuleSource> moddedRules = loadModdedOverworldRules();
            if (moddedRules.isEmpty()) {
                return;
            }
            Method baseMethod = root.getClass().getMethod("base");
            Method strataMethod = root.getClass().getMethod("strata");
            SurfaceRules.RuleSource base = (SurfaceRules.RuleSource) baseMethod.invoke(root);
            Class<?> nsCls = Reflect.type("terrablender.worldgen.surface.NamespacedSurfaceRuleSource");
            if (nsCls.isInstance(base)) {
                return;
            }
            SurfaceRules.RuleSource wrappedBase = (SurfaceRules.RuleSource) nsCls
                    .getConstructor(SurfaceRules.RuleSource.class, Map.class)
                    .newInstance(base, moddedRules);
            Object strata = strataMethod.invoke(root);
            Class<?> strataCls = Reflect.type("etcodehome.freeterraforged.world.worldgen.surface.rule.StrataRule");
            SurfaceRules.RuleSource wrapped = (SurfaceRules.RuleSource) root.getClass()
                    .getConstructor(SurfaceRules.RuleSource.class, strataCls)
                    .newInstance(wrappedBase, strata);
            out[0] = wrapped;
            if (LOGGED.compareAndSet(false, true)) {
                LeakPatches.LOGGER.info(
                        "Injected {} TerraBlender overworld surface rule namespaces into FreeTerraForged: {}",
                        moddedRules.size(),
                        moddedRules.keySet());
            }
        });
        synchronized (CACHE) {
            if (CACHE.size() > 64) {
                CACHE.clear();
            }
            CACHE.put(root, out[0]);
        }
        return out[0];
    }

    @SuppressWarnings("unchecked")
    private static Map<String, SurfaceRules.RuleSource> loadModdedOverworldRules() throws ReflectiveOperationException {
        Class<?> mgrCls = Reflect.type("terrablender.api.SurfaceRuleManager");
        Class<?> catCls = Reflect.type("terrablender.api.SurfaceRuleManager$RuleCategory");
        Object overworld = Enum.valueOf((Class<Enum>) catCls, "OVERWORLD");
        Field rulesField = Reflect.field(mgrCls, "surfaceRules");
        Map<Object, Map<String, SurfaceRules.RuleSource>> byCat =
                (Map<Object, Map<String, SurfaceRules.RuleSource>>) rulesField.get(null);
        if (byCat == null) {
            return Map.of();
        }
        Map<String, SurfaceRules.RuleSource> overworldRules = byCat.get(overworld);
        if (overworldRules == null || overworldRules.isEmpty()) {
            return Map.of();
        }
        Map<String, SurfaceRules.RuleSource> copy = new HashMap<>();
        for (Map.Entry<String, SurfaceRules.RuleSource> entry : overworldRules.entrySet()) {
            String ns = entry.getKey();
            SurfaceRules.RuleSource src = entry.getValue();
            if (ns != null && !"minecraft".equals(ns) && src != null) {
                copy.put(ns, src);
            }
        }
        return copy;
    }
}
