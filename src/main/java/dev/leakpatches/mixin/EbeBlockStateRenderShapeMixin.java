package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for {@code BlockBehaviour$BlockStateBase}. Eliminates per-lookup
 * {@code CallbackInfoReturnable} allocation from Enhanced Block Entities's
 * {@code enhanced_bes$overrideRenderType} cancellable HEAD inject on {@code getRenderShape()}.
 */
@Pseudo
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase", remap = false, priority = 2000)
public abstract class EbeBlockStateRenderShapeMixin {}
