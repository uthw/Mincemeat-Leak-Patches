package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avoids calling setChanged() every single server tick on already-populated bounty boards. */
@Pseudo
@Mixin(targets = "io.ejekta.bountiful.content.board.BoardBlockEntity", remap = false)
public abstract class BountifulBoardBlockEntityMixin {
    @Shadow(remap = false)
    private boolean isPristine() {
        throw new AssertionError();
    }

    @Inject(method = "tryInitialPopulation", at = @At("HEAD"), cancellable = true, remap = false)
    private void leakpatches$skipDirtyIfPopulated(CallbackInfo ci) {
        if (!this.isPristine()) {
            ci.cancel();
        }
    }
}
