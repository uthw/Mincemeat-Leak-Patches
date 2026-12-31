package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for Scaling Health's {@code DifficultyMechanics$Multipliers}. Replaces
 * {@code getScale(Level, Biome)} so it caches by {@code ResourceLocation} keys instead of
 * pinning {@code Level} and {@code ServerLevel} instances indefinitely.
 */
@Pseudo
@Mixin(targets = "net.silentchaos512.scalinghealth.resources.mechanics.DifficultyMechanics$Multipliers", remap = false)
public abstract class ScalingHealthMultipliersMixin {}
