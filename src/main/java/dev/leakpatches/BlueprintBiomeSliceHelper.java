package dev.leakpatches;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Invokes Blueprint's {@code ModdedBiomeSlice} / {@code ModdedBiomeProvider} methods without a
 * compile-time jar dependency and without per-call reflection allocation.
 */
public final class BlueprintBiomeSliceHelper {
    public static final boolean AVAILABLE;
    private static final MethodHandle SLICE_WEIGHT;
    private static final MethodHandle SLICE_PROVIDER;
    private static final MethodHandle PROVIDER_GET_NOISE_BIOME;

    static {
        boolean ok = false;
        MethodHandle weight = null;
        MethodHandle provider = null;
        MethodHandle getBiome = null;
        try {
            Class<?> sliceClass = Class.forName("com.teamabnormals.blueprint.common.world.modification.ModdedBiomeSlice");
            Class<?> providerClass = Class.forName("com.teamabnormals.blueprint.core.util.BiomeUtil$ModdedBiomeProvider");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            weight = lookup.findVirtual(sliceClass, "weight", MethodType.methodType(int.class))
                    .asType(MethodType.methodType(int.class, Object.class));
            provider = lookup.findVirtual(sliceClass, "provider", MethodType.methodType(providerClass))
                    .asType(MethodType.methodType(Object.class, Object.class));
            getBiome = lookup.findVirtual(
                            providerClass,
                            "getNoiseBiome",
                            MethodType.methodType(
                                    Holder.class,
                                    int.class,
                                    int.class,
                                    int.class,
                                    Climate.Sampler.class,
                                    BiomeSource.class,
                                    Registry.class
                            ))
                    .asType(MethodType.methodType(
                            Holder.class,
                            Object.class,
                            int.class,
                            int.class,
                            int.class,
                            Climate.Sampler.class,
                            BiomeSource.class,
                            Registry.class
                    ));
            ok = true;
        } catch (Throwable t) {
            LeakPatches.LOGGER.warn("Disabling Blueprint ModdedBiomeSource zero-alloc optimization: {}", t.toString());
        }
        AVAILABLE = ok;
        SLICE_WEIGHT = weight;
        SLICE_PROVIDER = provider;
        PROVIDER_GET_NOISE_BIOME = getBiome;
    }

    private BlueprintBiomeSliceHelper() {}

    public static int sliceWeight(Object slice) {
        try {
            return (int) SLICE_WEIGHT.invokeExact(slice);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    public static Object sliceProvider(Object slice) {
        try {
            return (Object) SLICE_PROVIDER.invokeExact(slice);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    @SuppressWarnings("unchecked")
    public static Holder<Biome> getNoiseBiome(
            Object provider,
            int x,
            int y,
            int z,
            Climate.Sampler sampler,
            BiomeSource originalSource,
            Registry<Biome> biomes
    ) {
        try {
            return (Holder<Biome>) PROVIDER_GET_NOISE_BIOME.invokeExact(
                    provider, x, y, z, sampler, originalSource, biomes);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
