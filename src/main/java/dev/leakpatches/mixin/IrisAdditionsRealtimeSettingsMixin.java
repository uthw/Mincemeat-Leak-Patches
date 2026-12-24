package dev.leakpatches.mixin;

import dev.leakpatches.IrisAdditionsPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces regex scanning over StringBuilder with fast indexOf("settingsUniform_"). */
@Pseudo
@Mixin(targets = "com.spaceagle17.irisadditions.realtime.RealtimeSettings", remap = false)
public abstract class IrisAdditionsRealtimeSettingsMixin {
    @Inject(method = "declarationsFor", at = @At("HEAD"), cancellable = true, remap = false)
    private void leakpatches$fastDeclarations(CharSequence source, CallbackInfoReturnable<String> cir) {
        String fast = IrisAdditionsPatch.fastDeclarationsFor(this, source);
        if (fast != null) {
            cir.setReturnValue(fast);
        }
    }
}
