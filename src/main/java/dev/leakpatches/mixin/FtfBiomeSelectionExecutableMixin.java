package dev.leakpatches.mixin;

import dev.leakpatches.FtfDeferredBiomeFixHelper;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents {@code terrablender:deferred_placeholder} from leaking out of FreeTerraForged's
 * secondary biome-selection decorators (e.g. {@code TerrainBiomeRoleSelection} around
 * beaches/riverbanks or {@code UndergroundBiomeBanding} near the surface) by re-evaluating the
 * decoration pipeline against the provider's fallback table when a deferred marker is returned.
 */
@Pseudo
@Mixin(targets = "etcodehome.freeterraforged.world.worldgen.runtime.WorldgenBiomeSelection$Executable", remap = false)
public abstract class FtfBiomeSelectionExecutableMixin {
    @Redirect(
            method = {"select", "resolveDetailedOwnedInCell"},
            at = @At(
                    value = "INVOKE",
                    target = "Letcodehome/freeterraforged/world/worldgen/runtime/WorldgenPlans$SelectionDecoration;apply(Letcodehome/freeterraforged/world/worldgen/runtime/WorldgenPlans$ProviderResult;Letcodehome/freeterraforged/world/worldgen/runtime/WorldgenPlans$SpatialResult;Lnet/minecraft/world/level/biome/Climate$TargetPoint;IIILnet/minecraft/world/level/biome/Climate$Sampler;Letcodehome/freeterraforged/world/worldgen/GeneratorContext;)Lnet/minecraft/core/Holder;",
                    remap = false
            ),
            remap = false
    )
    private Holder<Biome> leakpatches$fallbackOnDeferredPlaceholder(
            @Coerce Object decoration,
            @Coerce Object selection,
            @Coerce Object spatial,
            Climate.TargetPoint target,
            int quartX,
            int quartY,
            int quartZ,
            Climate.Sampler sampler,
            @Coerce Object surfaceContext
    ) {
        return FtfDeferredBiomeFixHelper.applyDecorationWithDeferredFallback(
                this, decoration, selection, spatial, target, quartX, quartY, quartZ, sampler, surfaceContext
        );
    }
}
