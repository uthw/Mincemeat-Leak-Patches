package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Anchor mixin for Embeddium's {@code LightDataAccess}. Eliminates per-lookup
 * {@code CallbackInfoReturnable} and {@code Integer} boxing from SodiumDynamicLights's
 * {@code @Inject(cancellable = true)} on {@code getLightmap(int)} in
 * {@code LeakPatchesMixinPlugin.postApply}.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess", remap = false, priority = 2000)
public abstract class SdlLightDataAccessMixin {}
