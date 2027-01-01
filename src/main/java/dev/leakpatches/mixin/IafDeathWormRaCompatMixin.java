package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for wrapping Ice and Fire SpawnDeathWorm against Respawning Animals CHUNK_GENERATION blocking. */
@Pseudo
@Mixin(targets = "com.iafenvoy.iceandfire.world.feature.SpawnDeathWorm", remap = false)
public abstract class IafDeathWormRaCompatMixin {}
