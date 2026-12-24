package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears {@code IrisFlwPrograms.owner} and {@code brokenFor} when {@code clear()} runs. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.flywheel.IrisFlwPrograms", remap = false)
public abstract class IrisFlwProgramsMixin {
    @Inject(method = "clear", at = @At("RETURN"), remap = false)
    private static void leakpatches$clearOwner(CallbackInfo ci) {
        EmberlensPatch.clearFlywheelOwner();
    }
}
