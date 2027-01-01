package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for wrapping Savage & Ravage EnclosureFeature against Respawning Animals CHUNK_GENERATION blocking. */
@Pseudo
@Mixin(targets = "com.teamabnormals.savage_and_ravage.common.levelgen.feature.EnclosureFeature", remap = false)
public abstract class SrEnclosureFeatureRaCompatMixin {}
