package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * {@code BlueprintTreeFeature} stores per-placement {@code BlockPos}/{@code BlockState} collections
 * on the singleton {@code Feature} instance. Concurrent worldgen threads (e.g. SuperChunk/C2ME)
 * mutate and iterate those fields simultaneously, throwing {@code ConcurrentModificationException}
 * and leaving chunks broken. {@link dev.leakpatches.LeakPatchesMixinPlugin} marks
 * {@code place} ({@code m_142674_}) {@code synchronized} so each tree feature instance is
 * thread-safe.
 */
@Pseudo
@Mixin(targets = "com.teamabnormals.blueprint.common.levelgen.feature.BlueprintTreeFeature", remap = false)
public abstract class BlueprintTreeFeatureMixin {}
