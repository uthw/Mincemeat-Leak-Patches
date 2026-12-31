package dev.leakpatches;

import com.mojang.datafixers.util.Pair;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Fixes Scaling Health's {@code DifficultyMechanics.Multipliers.scaleMap} leak: it caches
 * {@code Pair<Level, Biome> -> Double} forever (including on the static
 * {@code DEFAULT_MULTIPLIERS} instance), pinning dead {@code ServerLevel}s and
 * {@code IntegratedServer}s across world switches even though it only reads the dimension
 * and biome {@link ResourceLocation} keys.
 *
 * <p>Replaces {@code getScale(Level, Biome)} with a thread-safe per-instance cache keyed
 * purely by {@code Pair<ResourceLocation, ResourceLocation>} (zero {@code Level}/{@code Biome}
 * retention) and clears {@code DEFAULT_MULTIPLIERS.scaleMap} on server stop.
 */
public final class ScalingHealthPatch {
    private static final String DIFFICULTY_MECHANICS =
            "net.silentchaos512.scalinghealth.resources.mechanics.DifficultyMechanics";
    private static final String MULTIPLIERS = DIFFICULTY_MECHANICS + "$Multipliers";
    private static final Reflect.Patch PATCH = new Reflect.Patch("scalinghealth", "Scaling Health Multipliers cache");

    private static final Map<Object, CachedMultipliers> CACHES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Field locationMultipliersField;
    private static volatile Field biomesField;
    private static volatile Field dimensionsField;
    private static volatile boolean fieldsResolved;

    private ScalingHealthPatch() {}

    @SuppressWarnings("unchecked")
    public static double getScale(Object multipliers, Level world, Biome biome) {
        if (multipliers == null || world == null || biome == null) return 1.0;
        try {
            CachedMultipliers cached = CACHES.get(multipliers);
            if (cached == null) {
                ensureFields();
                List<Pair<Double, Pair<List<ResourceLocation>, List<ResourceLocation>>>> locMults =
                        (List<Pair<Double, Pair<List<ResourceLocation>, List<ResourceLocation>>>>)
                                locationMultipliersField.get(multipliers);
                List<ResourceLocation> biomes = (List<ResourceLocation>) biomesField.get(multipliers);
                List<ResourceLocation> dims = (List<ResourceLocation>) dimensionsField.get(multipliers);
                cached = new CachedMultipliers(locMults, biomes, dims);
                synchronized (CACHES) {
                    CachedMultipliers existing = CACHES.get(multipliers);
                    if (existing != null) {
                        cached = existing;
                    } else {
                        CACHES.put(multipliers, cached);
                    }
                }
            }
            if (cached.empty) return 1.0;
            ResourceLocation dim = world.dimension().location();
            ResourceLocation biomeKey = ForgeRegistries.BIOMES.getKey(biome);
            Pair<ResourceLocation, ResourceLocation> key = Pair.of(dim, biomeKey);
            Double hit = cached.scaleByKey.get(key);
            if (hit != null) return hit;
            double value = cached.compute(dim, biomeKey);
            cached.scaleByKey.put(key, value);
            return value;
        } catch (Throwable t) {
            PATCH.run(() -> {
                throw new RuntimeException("Failed to evaluate Scaling Health multiplier", t);
            });
            return 1.0;
        }
    }

    static void serverStopped() {
        PATCH.run(() -> {
            Class<?> cls = Class.forName(DIFFICULTY_MECHANICS, false, ScalingHealthPatch.class.getClassLoader());
            if (!UnsafeAccess.isInitialized(cls)) return;
            Object defaults = Reflect.field(cls, "DEFAULT_MULTIPLIERS").get(null);
            if (defaults == null) return;
            Object scaleMap = Reflect.field(defaults.getClass(), "scaleMap").get(defaults);
            if (scaleMap instanceof Map<?, ?> map) {
                map.clear();
            }
        });
    }

    private static void ensureFields() throws ReflectiveOperationException {
        if (fieldsResolved) return;
        synchronized (ScalingHealthPatch.class) {
            if (fieldsResolved) return;
            Class<?> cls = Reflect.type(MULTIPLIERS);
            locationMultipliersField = Reflect.field(cls, "locationMultipliers");
            biomesField = Reflect.field(cls, "biomes");
            dimensionsField = Reflect.field(cls, "dimensions");
            fieldsResolved = true;
        }
    }

    private static final class CachedMultipliers {
        final List<Pair<Double, Pair<List<ResourceLocation>, List<ResourceLocation>>>> locationMultipliers;
        final List<ResourceLocation> biomes;
        final List<ResourceLocation> dimensions;
        final boolean empty;
        final ConcurrentHashMap<Pair<ResourceLocation, ResourceLocation>, Double> scaleByKey;

        CachedMultipliers(
                List<Pair<Double, Pair<List<ResourceLocation>, List<ResourceLocation>>>> locationMultipliers,
                List<ResourceLocation> biomes,
                List<ResourceLocation> dimensions) {
            this.locationMultipliers = locationMultipliers;
            this.biomes = biomes;
            this.dimensions = dimensions;
            this.empty = locationMultipliers == null || locationMultipliers.isEmpty();
            this.scaleByKey = this.empty ? null : new ConcurrentHashMap<>();
        }

        double compute(ResourceLocation dim, ResourceLocation biomeKey) {
            if (!dimensions.contains(dim) && !biomes.contains(biomeKey)) {
                return 1.0;
            }
            double biomeAndDim = 1.0;
            double biomeOnly = 1.0;
            double dimOnly = 1.0;
            for (Pair<Double, Pair<List<ResourceLocation>, List<ResourceLocation>>> entry : locationMultipliers) {
                List<ResourceLocation> bList = entry.getSecond().getFirst();
                List<ResourceLocation> dList = entry.getSecond().getSecond();
                boolean bMatch = bList.contains(biomeKey);
                boolean dMatch = dList.contains(dim);
                double factor = entry.getFirst();
                if (bMatch && dMatch) biomeAndDim *= factor;
                if (bMatch && dList.isEmpty()) biomeOnly *= factor;
                if (dMatch && bList.isEmpty()) dimOnly *= factor;
            }
            return biomeAndDim * biomeOnly * dimOnly;
        }
    }
}
