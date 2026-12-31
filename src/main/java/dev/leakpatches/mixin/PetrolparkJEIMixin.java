package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for {@code PetrolparkJEI}. Updates {@code PetrolparkCategoryBuilder.helpers}
 * before {@code loadCategories()} runs so reloads do not chain stale {@code JeiHelpers} instances.
 */
@Pseudo
@Mixin(targets = "com.petrolpark.compat.jei.PetrolparkJEI", remap = false)
public abstract class PetrolparkJEIMixin {}
