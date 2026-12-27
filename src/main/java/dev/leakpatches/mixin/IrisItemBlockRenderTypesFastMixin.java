package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for {@code ItemBlockRenderTypes}. Eliminates per-lookup
 * {@code CallbackInfoReturnable} allocation from Iris/Emberlens's
 * {@code iris$setCustomRenderType} cancellable HEAD inject on {@code getRenderLayers(BlockState)}.
 */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.ItemBlockRenderTypes", remap = false, priority = 2000)
public abstract class IrisItemBlockRenderTypesFastMixin {}
