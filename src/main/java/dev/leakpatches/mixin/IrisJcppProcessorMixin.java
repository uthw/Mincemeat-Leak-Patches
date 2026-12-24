package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Speeds up JCPP preprocessing by stripping pure // comment lines and unused BIOME_* macros. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
public abstract class IrisJcppProcessorMixin {
    @ModifyVariable(method = "glslPreprocessSource", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static String leakpatches$stripCommentLines(String source) {
        return EmberlensPatch.stripPureLineComments(source);
    }

    @ModifyVariable(method = "glslPreprocessSource", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static Iterable<?> leakpatches$filterBiomeDefines(Iterable<?> defines, String source) {
        return EmberlensPatch.filterJcppDefines(source, defines);
    }
}
