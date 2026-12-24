package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Prevents EnderIO from registering {@code enderio:shimmer} at all.
 * Actual bytecode edit happens in {@code LeakPatchesMixinPlugin.postApply}.
 */
@Pseudo
@Mixin(targets = "com.enderio.base.common.init.EIOEnchantments", remap = false)
public abstract class EnderIOEnchantmentsMixin {}
