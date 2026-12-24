package dev.leakpatches.mixin;

import dev.leakpatches.BountifulPatch;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces Bountiful's O(all tags) stream scan with Registry.getTag(TagKey). */
@Pseudo
@Mixin(targets = "io.ejekta.bountiful.util.ExtMiscKt", remap = false)
public abstract class BountifulExtMiscMixin {
    @Inject(method = "getRegistryTags", at = @At("HEAD"), cancellable = true, remap = false)
    private static <T> void leakpatches$fastGetRegistryTags(
            RegistryAccess reg, TagKey<T> tagKey, CallbackInfoReturnable<List<T>> cir) {
        cir.setReturnValue(BountifulPatch.getRegistryTagsFast(reg, tagKey));
    }
}
