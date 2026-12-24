package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces Iris's level-capturing world info uniform lambdas with dynamic lookups. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.IrisExclusiveUniforms$WorldInfoUniforms", remap = false)
public abstract class IrisWorldInfoUniformsMixin {
    @Inject(method = "addWorldInfoUniforms", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$useDynamicLevel(@Coerce Object uniformHolder, CallbackInfo ci) {
        if (EmberlensPatch.registerWorldInfoUniforms(uniformHolder)) {
            ci.cancel();
        }
    }
}
