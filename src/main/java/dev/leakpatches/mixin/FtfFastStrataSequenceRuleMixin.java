package dev.leakpatches.mixin;

import dev.leakpatches.FtfTerraBlenderSurfaceHelper;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restores TerraBlender modded overworld surface rules in FreeTerraForged worlds. */
@Pseudo
@Mixin(targets = "etcodehome.freeterraforged.world.worldgen.surface.rule.FastStrataSequenceRule", remap = false)
public abstract class FtfFastStrataSequenceRuleMixin {
    @Inject(method = "optimize", at = @At("RETURN"), cancellable = true, remap = false)
    private static void leakpatches$injectTerraBlenderRules(
            SurfaceRules.RuleSource root, CallbackInfoReturnable<SurfaceRules.RuleSource> cir) {
        SurfaceRules.RuleSource result = cir.getReturnValue();
        SurfaceRules.RuleSource wrapped = FtfTerraBlenderSurfaceHelper.wrapOptimized(result);
        if (wrapped != result) {
            cir.setReturnValue(wrapped);
        }
    }
}
