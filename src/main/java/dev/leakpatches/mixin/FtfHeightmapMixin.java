package dev.leakpatches.mixin;

import dev.leakpatches.FtfRiverFixHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In FreeTerraForged uplift continents, {@code Heightmap.applyTerrain} blends {@code cell.height}
 * down across coastal transitions ({@code ContinentLerper2}) and low valleys without attenuating
 * {@code cell.waterTable}. Clamping {@code cell.waterTable} right after {@code applyTerrain} keeps
 * water within the surrounding terrain height while preserving normal inland carved rivers and
 * sea-level mouths.
 */
@Pseudo
@Mixin(targets = "etcodehome.freeterraforged.world.worldgen.cell.heightmap.Heightmap", remap = false)
public abstract class FtfHeightmapMixin {
    @Inject(
            method = "applyTerrain(Letcodehome/freeterraforged/world/worldgen/cell/Cell;FF)V",
            at = @At("RETURN"),
            remap = false
    )
    private void leakpatches$clampRiverWaterTable(@Coerce Object cell, float x, float z, CallbackInfo ci) {
        FtfRiverFixHelper.clampWaterTableToTerrain(this, cell);
    }
}
