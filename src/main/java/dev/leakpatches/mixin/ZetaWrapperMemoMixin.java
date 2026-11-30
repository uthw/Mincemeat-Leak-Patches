package dev.leakpatches.mixin;

import dev.leakpatches.MainThreads;
import java.util.function.Function;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Worker threads have no tick on which ZetaMemoPatch could clear their slots, so don't cache there. */
@Pseudo
@Mixin(targets = "com.misanthropy.collections_of_optimizations.core.ZetaWrapperMemo$Memo", remap = false)
public abstract class ZetaWrapperMemoMixin {
    @Shadow(remap = false)
    @Final
    private Function<Object, Object> delegate;

    @Inject(method = "apply(Ljava/lang/Object;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, remap = false)
    private void leakpatches$mainThreadsOnly(Object event, CallbackInfoReturnable<Object> cir) {
        if (!MainThreads.isCurrent()) cir.setReturnValue(this.delegate.apply(event));
    }
}
