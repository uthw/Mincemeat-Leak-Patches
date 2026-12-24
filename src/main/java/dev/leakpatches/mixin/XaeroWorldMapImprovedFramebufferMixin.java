package dev.leakpatches.mixin;

import dev.leakpatches.GnetumXaeroPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.map.graphics.ImprovedFramebuffer", remap = false)
public abstract class XaeroWorldMapImprovedFramebufferMixin {
    @Inject(method = "detectOptifineFBOs", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$ignoreGnetumFbo(CallbackInfo ci) {
        if (GnetumXaeroPatch.isGnetumRendering()) {
            ci.cancel();
        }
    }
}
