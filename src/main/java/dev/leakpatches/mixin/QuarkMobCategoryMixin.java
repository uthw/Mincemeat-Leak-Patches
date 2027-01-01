package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for Quark custom MobCategory patching in LeakPatchesMixinPlugin. */
@Pseudo
@Mixin(targets = {
        "org.violetmoon.quark.content.mobs.module.ToretoiseModule",
        "org.violetmoon.quark.content.mobs.module.StonelingsModule",
        "org.violetmoon.quark.content.mobs.module.FoxhoundModule",
        "org.violetmoon.quark.content.mobs.entity.Stoneling"
}, remap = false)
public abstract class QuarkMobCategoryMixin {}
