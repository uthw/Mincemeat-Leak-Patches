package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Syncs DHCompatInternal.dhEnabled before checkFrame() when no Iris pipeline is active yet. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.dh.DHCompatInternal", remap = false)
public abstract class IrisDhCompatInternalMixin {
    @Inject(method = "checkFrame", at = @At("HEAD"), remap = false)
    private static void leakpatches$syncBeforeCheckFrame(CallbackInfoReturnable<Boolean> cir) {
        EmberlensPatch.syncDhStateBeforeCheckFrame();
    }
}
