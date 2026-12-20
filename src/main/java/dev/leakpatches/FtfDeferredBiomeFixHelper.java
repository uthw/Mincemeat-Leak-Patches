package dev.leakpatches;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

/**
 * Resolves {@code terrablender:deferred_placeholder} back to FreeTerraForged's fallback biome
 * table when a secondary selection decorator (such as {@code TerrainBiomeRoleSelection} on dry
 * riverbanks/beaches or {@code UndergroundBiomeBanding} near the surface) re-queries a regional
 * TerraBlender table that deferred that climate slot.
 */
public final class FtfDeferredBiomeFixHelper {
    private static final ResourceLocation DEFERRED_PLACEHOLDER_ID =
            new ResourceLocation("terrablender", "deferred_placeholder");
    private static final AtomicBoolean LOGGED_FAILURE = new AtomicBoolean(false);

    private FtfDeferredBiomeFixHelper() {}

    private static final class Bindings {
        private static final MethodHandle DECORATION_APPLY;
        private static final boolean FALLBACK_AVAILABLE;
        private static final MethodHandle EXECUTABLE_PROVIDERS;
        private static final MethodHandle PROVIDERS_DEFERRED;
        private static final MethodHandle PROVIDERS_FALLBACK;
        private static final MethodHandle PROVIDERS_PROJECT_TARGET;
        private static final MethodHandle RESULT_DOMAIN;
        private static final MethodHandle RESULT_USED_FALLBACK;
        private static final MethodHandle RESULT_TARGET;
        private static final MethodHandle NEW_PROVIDER_RESULT;

        static {
            MethodHandle decorationApply = null;
            boolean fallbackAvailable = false;
            MethodHandle executableProviders = null;
            MethodHandle providersDeferred = null;
            MethodHandle providersFallback = null;
            MethodHandle providersProjectTarget = null;
            MethodHandle resultDomain = null;
            MethodHandle resultUsedFallback = null;
            MethodHandle resultTarget = null;
            MethodHandle newProviderResult = null;

            try {
                MethodHandles.Lookup publicLookup = MethodHandles.publicLookup();
                ClassLoader loader = FtfDeferredBiomeFixHelper.class.getClassLoader();
                Class<?> executableClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenBiomeSelection$Executable",
                        false,
                        loader
                );
                Class<?> providersClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenPlans$ProviderSelection",
                        false,
                        loader
                );
                Class<?> providerResultClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenPlans$ProviderResult",
                        false,
                        loader
                );
                Class<?> spatialResultClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenPlans$SpatialResult",
                        false,
                        loader
                );
                Class<?> decorationClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenPlans$SelectionDecoration",
                        false,
                        loader
                );
                Class<?> generatorContextClass = Class.forName(
                        "etcodehome.freeterraforged.world.worldgen.GeneratorContext",
                        false,
                        loader
                );

                decorationApply = publicLookup.findVirtual(
                        decorationClass,
                        "apply",
                        MethodType.methodType(
                                Holder.class,
                                providerResultClass,
                                spatialResultClass,
                                Climate.TargetPoint.class,
                                int.class,
                                int.class,
                                int.class,
                                Climate.Sampler.class,
                                generatorContextClass
                        )
                ).asType(MethodType.methodType(
                        Holder.class,
                        Object.class,
                        Object.class,
                        Object.class,
                        Climate.TargetPoint.class,
                        int.class,
                        int.class,
                        int.class,
                        Climate.Sampler.class,
                        Object.class
                ));

                Field providersField = executableClass.getDeclaredField("providers");
                providersField.setAccessible(true);
                executableProviders = MethodHandles.lookup().unreflectGetter(providersField)
                        .asType(MethodType.methodType(Object.class, Object.class));

                providersDeferred = publicLookup.findVirtual(
                        providersClass, "deferredPlaceholder", MethodType.methodType(Optional.class)
                ).asType(MethodType.methodType(Optional.class, Object.class));

                providersFallback = publicLookup.findVirtual(
                        providersClass, "fallback", MethodType.methodType(Optional.class)
                ).asType(MethodType.methodType(Optional.class, Object.class));

                providersProjectTarget = publicLookup.findVirtual(
                        providersClass,
                        "projectTarget",
                        MethodType.methodType(
                                Climate.TargetPoint.class,
                                ResourceLocation.class,
                                boolean.class,
                                Climate.TargetPoint.class
                        )
                ).asType(MethodType.methodType(
                        Climate.TargetPoint.class,
                        Object.class,
                        ResourceLocation.class,
                        boolean.class,
                        Climate.TargetPoint.class
                ));

                resultDomain = publicLookup.findVirtual(
                        providerResultClass, "domain", MethodType.methodType(ResourceLocation.class)
                ).asType(MethodType.methodType(ResourceLocation.class, Object.class));

                resultUsedFallback = publicLookup.findVirtual(
                        providerResultClass, "usedFallback", MethodType.methodType(boolean.class)
                ).asType(MethodType.methodType(boolean.class, Object.class));

                resultTarget = publicLookup.findVirtual(
                        providerResultClass, "target", MethodType.methodType(Climate.TargetPoint.class)
                ).asType(MethodType.methodType(Climate.TargetPoint.class, Object.class));

                newProviderResult = publicLookup.findConstructor(
                        providerResultClass,
                        MethodType.methodType(
                                void.class,
                                ResourceLocation.class,
                                Holder.class,
                                Holder.class,
                                boolean.class,
                                Climate.ParameterList.class,
                                Climate.TargetPoint.class
                        )
                ).asType(MethodType.methodType(
                        Object.class,
                        ResourceLocation.class,
                        Holder.class,
                        Holder.class,
                        boolean.class,
                        Climate.ParameterList.class,
                        Climate.TargetPoint.class
                ));

                fallbackAvailable = true;
            } catch (Throwable t) {
                LeakPatches.LOGGER.warn("FreeTerraForged deferred biome patch could not bind runtime handles", t);
            }

            DECORATION_APPLY = decorationApply;
            FALLBACK_AVAILABLE = fallbackAvailable;
            EXECUTABLE_PROVIDERS = executableProviders;
            PROVIDERS_DEFERRED = providersDeferred;
            PROVIDERS_FALLBACK = providersFallback;
            PROVIDERS_PROJECT_TARGET = providersProjectTarget;
            RESULT_DOMAIN = resultDomain;
            RESULT_USED_FALLBACK = resultUsedFallback;
            RESULT_TARGET = resultTarget;
            NEW_PROVIDER_RESULT = newProviderResult;
        }
    }

    @SuppressWarnings("unchecked")
    public static Holder<Biome> applyDecorationWithDeferredFallback(
            Object executable,
            Object decoration,
            Object selection,
            Object spatial,
            Climate.TargetPoint target,
            int quartX,
            int quartY,
            int quartZ,
            Climate.Sampler sampler,
            Object surfaceContext
    ) {
        Holder<Biome> decorated = invokeDecorationApply(
                decoration, selection, spatial, target, quartX, quartY, quartZ, sampler, surfaceContext
        );
        if (decorated == null || !decorated.is(DEFERRED_PLACEHOLDER_ID) || !Bindings.FALLBACK_AVAILABLE) {
            return decorated;
        }
        try {
            if ((boolean) Bindings.RESULT_USED_FALLBACK.invokeExact(selection)) {
                return decorated;
            }
            Object providers = Bindings.EXECUTABLE_PROVIDERS.invokeExact(executable);
            if (providers == null) {
                return decorated;
            }
            Optional<Holder<Biome>> deferredOpt =
                    (Optional<Holder<Biome>>) Bindings.PROVIDERS_DEFERRED.invokeExact(providers);
            if (deferredOpt.isEmpty() || !deferredOpt.get().equals(decorated)) {
                return decorated;
            }
            Optional<Climate.ParameterList<Holder<Biome>>> fallbackOpt =
                    (Optional<Climate.ParameterList<Holder<Biome>>>) Bindings.PROVIDERS_FALLBACK.invokeExact(providers);
            if (fallbackOpt.isEmpty()) {
                return decorated;
            }
            ResourceLocation domain = (ResourceLocation) Bindings.RESULT_DOMAIN.invokeExact(selection);
            Climate.TargetPoint selectionTarget = (Climate.TargetPoint) Bindings.RESULT_TARGET.invokeExact(selection);
            Climate.TargetPoint fallbackTarget = (Climate.TargetPoint) Bindings.PROVIDERS_PROJECT_TARGET.invokeExact(
                    providers, domain, true, selectionTarget
            );
            Climate.ParameterList<Holder<Biome>> fallbackTable = fallbackOpt.get();
            Holder<Biome> fallbackSelected = fallbackTable.findValue(fallbackTarget);
            Object fallbackResult = Bindings.NEW_PROVIDER_RESULT.invokeExact(
                    domain, fallbackSelected, fallbackSelected, true, fallbackTable, fallbackTarget
            );
            return invokeDecorationApply(
                    decoration, fallbackResult, spatial, fallbackTarget, quartX, quartY, quartZ, sampler, surfaceContext
            );
        } catch (Throwable t) {
            if (LOGGED_FAILURE.compareAndSet(false, true)) {
                LeakPatches.LOGGER.warn("Failed to resolve TerraBlender deferred placeholder fallback", t);
            }
            return decorated;
        }
    }

    @SuppressWarnings("unchecked")
    private static Holder<Biome> invokeDecorationApply(
            Object decoration,
            Object selection,
            Object spatial,
            Climate.TargetPoint target,
            int quartX,
            int quartY,
            int quartZ,
            Climate.Sampler sampler,
            Object surfaceContext
    ) {
        if (Bindings.DECORATION_APPLY == null) {
            throw new IllegalStateException("FreeTerraForged SelectionDecoration.apply handle unavailable");
        }
        try {
            return (Holder<Biome>) Bindings.DECORATION_APPLY.invokeExact(
                    decoration, selection, spatial, target, quartX, quartY, quartZ, sampler, surfaceContext
            );
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
