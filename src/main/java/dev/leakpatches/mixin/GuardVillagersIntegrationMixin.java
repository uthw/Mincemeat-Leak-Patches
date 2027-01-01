package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for the compatibility patch in LeakPatchesMixinPlugin. */
@Pseudo
@Mixin(targets = {
        "io.github.overlordsiii.villagernames.integration.guardvillagers.GuardVillagersIntegration"
}, remap = false)
public abstract class GuardVillagersIntegrationMixin {}
