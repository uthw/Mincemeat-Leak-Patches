package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for the compatibility patch in LeakPatchesMixinPlugin. */
@Pseudo
@Mixin(targets = {
        "commoble.jumbofurnace.client.jei.JumboSmeltingCategory",
        "commoble.jumbofurnace.client.jei.JumboFurnaceUpgradeCategory"
}, remap = false)
public abstract class JumboFurnaceJeiMixin {}
