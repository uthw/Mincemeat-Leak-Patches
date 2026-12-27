package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for {@code SodiumDynamicLights}. Replaces the locked {@code HashMap$KeyIterator}
 * lookup in {@code getDynamicLightLevel(BlockPos)} with a lock-free volatile array snapshot in
 * {@code LeakPatchesMixinPlugin.postApply}.
 */
@Pseudo
@Mixin(targets = "toni.sodiumdynamiclights.SodiumDynamicLights", remap = false, priority = 2000)
public abstract class SodiumDynamicLightsMixin {}
