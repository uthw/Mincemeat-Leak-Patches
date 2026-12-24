package dev.leakpatches.mixin;

import dev.leakpatches.SwayingGardenPatch;
import java.util.List;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Caches IrisAttach.getBlocks() and resolves plain block IDs in O(1). */
@Pseudo
@Mixin(targets = "xueluoanping.swayinggarden.client.shader.IrisAttach", remap = false)
public abstract class SwayingGardenIrisAttachMixin {
    @Inject(method = "getBlocks", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$cachedGetBlocks(
            List<? extends String> strings, CallbackInfoReturnable<List<BlockState>> cir) {
        List<BlockState> cached = SwayingGardenPatch.getCached(strings);
        if (cached != null) {
            cir.setReturnValue(cached);
            return;
        }
        SwayingGardenPatch.enterFallback();
    }

    @Inject(method = "getBlocks", at = @At("RETURN"), remap = false)
    private static void leakpatches$storeGetBlocks(
            List<? extends String> strings, CallbackInfoReturnable<List<BlockState>> cir) {
        SwayingGardenPatch.exitAndCache(strings, cir.getReturnValue());
    }
}
