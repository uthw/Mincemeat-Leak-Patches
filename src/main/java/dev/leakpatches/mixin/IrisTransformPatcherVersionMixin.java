package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replaces TransformPatcher's backtracking DOTALL #version regex with a linear scan. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.transform.TransformPatcher$2", remap = false)
public abstract class IrisTransformPatcherVersionMixin {
    @Redirect(
            method = "parseTranslationUnit",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/regex/Pattern;matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;"),
            remap = false)
    private Matcher leakpatches$fastVersionMatcher(Pattern pattern, CharSequence input) {
        return EmberlensPatch.fastVersionMatcher(input);
    }
}
