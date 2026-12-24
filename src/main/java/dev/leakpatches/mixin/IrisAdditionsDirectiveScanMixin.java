package dev.leakpatches.mixin;

import dev.leakpatches.IrisAdditionsPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Skips lexing non-directive GLSL lines in IrisAdditions' DirectiveScan.read(). */
@Pseudo
@Mixin(targets = "com.spaceagle17.irisadditions.realtime.RealtimeSettings$DirectiveScan", remap = false)
public abstract class IrisAdditionsDirectiveScanMixin {
    @ModifyVariable(method = "read", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false)
    private String leakpatches$filterDirectives(String source) {
        return IrisAdditionsPatch.filterDirectiveLines(source);
    }
}
