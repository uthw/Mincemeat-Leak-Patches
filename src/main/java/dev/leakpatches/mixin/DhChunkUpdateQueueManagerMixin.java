package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for Distant Horizons 3.3.3's {@code ChunkUpdateQueueManager}. The debounce backoff is
 * injected in {@code LeakPatchesMixinPlugin.postApply} directly into bytecode to avoid reflection.
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager", remap = false)
public abstract class DhChunkUpdateQueueManagerMixin {}
