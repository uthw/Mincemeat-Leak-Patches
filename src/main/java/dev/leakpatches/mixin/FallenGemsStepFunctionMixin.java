package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Run postApply after Fallen Gems' default-priority return modifier. */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.placebo.util.StepFunction", priority = 2000, remap = false)
public abstract class FallenGemsStepFunctionMixin {}
