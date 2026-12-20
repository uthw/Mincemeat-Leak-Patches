package dev.leakpatches.mixin;

import dev.leakpatches.FtfRiverFixHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code UpliftRiverCarver.carveZone1Riverbed} calls {@code tag(cell, targetWaterLevel)}
 * unconditionally before {@code carve} checks {@code finalHeight < cell.height}. If a riverbed
 * pass did not lower {@code cell.height} (e.g. ocean seabed below {@code bedHeight}), restore the
 * pre-carve terrain/river metadata so uncarved cells are not treated as water channels.
 */
@Pseudo
@Mixin(targets = "etcodehome.freeterraforged.world.worldgen.cell.rivermap.river.UpliftRiverCarver", remap = false)
public abstract class FtfUpliftRiverCarverMixin {
    @Inject(
            method = "carve(Letcodehome/freeterraforged/world/worldgen/cell/Cell;FFFFFF)V",
            at = @At("HEAD"),
            remap = false
    )
    private void leakpatches$capturePreCarveState(
            @Coerce Object cell,
            float prevX,
            float prevZ,
            float prevT,
            float currX,
            float currZ,
            float currT,
            CallbackInfo ci
    ) {
        FtfRiverFixHelper.capturePreCarveState(cell);
    }

    @Inject(
            method = "carve(Letcodehome/freeterraforged/world/worldgen/cell/Cell;FFFFFF)V",
            at = @At("RETURN"),
            remap = false
    )
    private void leakpatches$restoreTagIfUncarved(
            @Coerce Object cell,
            float prevX,
            float prevZ,
            float prevT,
            float currX,
            float currZ,
            float currT,
            CallbackInfo ci
    ) {
        FtfRiverFixHelper.restoreTagIfUncarved(cell);
    }
}
