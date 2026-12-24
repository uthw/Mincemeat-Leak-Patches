package dev.leakpatches.mixin;

import com.mojang.datafixers.util.Either;
import dev.leakpatches.InlinePatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fast-rejects strings with no inline delimiters before MatchCacher runs unanchored regexes. */
@Pseudo
@Mixin(targets = "com.samsthenerd.inline.impl.MatchCacher", remap = false)
public abstract class InlineMatchCacherMixin {
    @Inject(method = "getMatch", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$fastReject(Either<?, ?> either, CallbackInfoReturnable<Object> cir) {
        Object empty = InlinePatch.fastReject(either);
        if (empty != null) {
            cir.setReturnValue(empty);
        }
    }
}
