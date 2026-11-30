package dev.leakpatches.mixin;

import dev.leakpatches.WeakIdentitySet;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** RSLS remembers every Level's random forever; C2ME's version of that random holds a reference to the Level. */
@Pseudo
@Mixin(targets = "com.ishland.fabric.rsls.common.WorldRandomHolder", remap = false)
public abstract class RslsWorldRandomHolderMixin {
    @Unique
    private static final Set<Object> leakpatches$randoms = WeakIdentitySet.create();

    @Inject(method = "putWorldRandom", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$put(Object random, CallbackInfo ci) {
        leakpatches$randoms.add(random);
        ci.cancel();
    }

    @Inject(method = "isWorldRandom", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$is(Object random, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(random != null && leakpatches$randoms.contains(random));
    }
}
