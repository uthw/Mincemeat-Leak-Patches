package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for wrapping Alex's Caves NaturalSpawnerMixin.ac_spawnMobsForChunkGeneration after it merges. */
@Pseudo
@Mixin(targets = "net.minecraft.world.level.NaturalSpawner", priority = 2000, remap = false)
public abstract class NaturalSpawnerRaCompatMixin {}
