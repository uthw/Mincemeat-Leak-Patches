package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for Sophisticated Storage in Motion's {@code MovingStorageItemRenderer}.
 * Recreates the cached dummy entity when {@code mc.level} changes so old {@code ClientLevel}s
 * are not retained by the singleton item renderers.
 */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorageinmotion.client.MovingStorageItemRenderer", remap = false)
public abstract class MovingStorageItemRendererMixin {}
