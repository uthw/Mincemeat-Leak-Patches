package dev.leakpatches.mixin;

import java.util.concurrent.ThreadPoolExecutor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** DH stops the progress loop on close but never shuts its executor down, leaking one thread per level. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.generation.queues.AbstractLodRequestState", remap = false)
public abstract class DhAbstractLodRequestStateMixin {
    @Shadow(remap = false)
    @Final
    private ThreadPoolExecutor progressUpdaterThread;

    @Inject(method = "closeAsync", at = @At("RETURN"), remap = false)
    private void leakpatches$shutdown(CallbackInfoReturnable<?> cir) {
        // Not shutdownNow(): the loop would log the interrupt as an error. It exits on its own flag.
        this.progressUpdaterThread.shutdown();
    }

    /** The ticker can still hold this state when it closes; don't submit to a closed executor. */
    @Inject(method = "startProgressUpdateThread", at = @At("HEAD"), cancellable = true, remap = false)
    private void leakpatches$noRestart(CallbackInfo ci) {
        if (this.progressUpdaterThread.isShutdown()) ci.cancel();
    }
}
