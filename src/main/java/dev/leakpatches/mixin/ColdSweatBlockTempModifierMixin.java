package dev.leakpatches.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Each modifier keeps up to 15 chunks between calls, loaded or not. Keep them for a single calculation only. */
@Pseudo
@Mixin(targets = "com.momosoftworks.coldsweat.api.temperature.modifier.BlockTempModifier", remap = false)
public abstract class ColdSweatBlockTempModifierMixin {
    @Shadow(remap = false)
    Map<?, ?> chunks;

    @Inject(method = "calculate", at = @At("RETURN"), remap = false)
    private void leakpatches$dropChunks(CallbackInfoReturnable<?> cir) {
        this.chunks.clear();
    }
}
