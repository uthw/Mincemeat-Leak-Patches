package dev.leakpatches.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips eagerly font-splitting Supplementaries' 50 KB Bee Movie and Credits Easter-egg strings
 * during {@code TextUtils.<clinit>}, patched in {@code LeakPatchesMixinPlugin.postApply}.
 */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.client.TextUtils", remap = false)
public abstract class SupplementariesTextUtilsMixin {
    @Inject(method = "renderScrollingText", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$skipEmptyScrollingText(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            Font font,
            float scale,
            List<FormattedCharSequence> lines,
            CallbackInfo ci) {
        if (lines == null || lines.isEmpty()) {
            ci.cancel();
        }
    }
}
