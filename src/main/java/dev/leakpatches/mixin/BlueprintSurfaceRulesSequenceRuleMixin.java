package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin so {@link dev.leakpatches.LeakPatchesMixinPlugin#postApply} replaces the per-block
 * {@code List.iterator()} allocation in {@code BlueprintSurfaceRules$SequenceRule.m_183550_} with
 * an indexed loop when backed by a {@code RandomAccess} list.
 */
@Pseudo
@Mixin(targets = "com.teamabnormals.blueprint.core.registry.BlueprintSurfaceRules$SequenceRule", remap = false)
public abstract class BlueprintSurfaceRulesSequenceRuleMixin {}
