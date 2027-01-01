package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for Respawning Animals AnimalSpawningHandler compatibility guards in LeakPatchesMixinPlugin. */
@Pseudo
@Mixin(targets = "fuzs.respawninganimals.handler.AnimalSpawningHandler", remap = false)
public abstract class RespawningAnimalsHandlerMixin {}
