package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Releases static GLSL parser/AST caches after shader pipeline creation and destruction. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public abstract class IrisRenderingPipelineMixin {
    @Inject(method = "<init>*", at = @At("RETURN"), remap = false)
    private void leakpatches$clearCachesAfterInit(CallbackInfo ci) {
        EmberlensPatch.clearParserCaches();
    }

    @Inject(method = "destroy", at = @At("RETURN"), remap = false)
    private void leakpatches$clearAfterDestroy(CallbackInfo ci) {
        EmberlensPatch.clearFlywheelOwnerIfMatches(this);
        EmberlensPatch.clearParserCaches();
    }
}
