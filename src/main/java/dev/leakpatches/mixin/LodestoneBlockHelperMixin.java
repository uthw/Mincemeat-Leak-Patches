package dev.leakpatches.mixin;

import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents Lodestone's {@code BlockHelper.getBlockEntitiesStream} (used by Malum's
 * {@code TouchOfDarknessHandler.checkForWeepingWell} on player ticks) from synchronously
 * force-generating or blocking the server thread on unloaded chunks via {@code Level.getChunk(BlockPos)}.
 */
@Mixin(targets = "team.lodestar.lodestone.helpers.BlockHelper", remap = false)
public abstract class LodestoneBlockHelperMixin {
    @Inject(
            method = "lambda$getBlockEntitiesStream$4(Lnet/minecraft/world/level/Level;Ljava/lang/Integer;Ljava/lang/Integer;)Ljava/util/stream/Stream;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void leakpatches$loadedChunksOnly(
            Level level,
            Integer blockX,
            Integer blockZ,
            CallbackInfoReturnable<Stream<BlockPos>> cir) {
        ChunkAccess chunk = level.getChunkSource().getChunkNow(blockX >> 4, blockZ >> 4);
        cir.setReturnValue(chunk == null ? Stream.empty() : chunk.getBlockEntitiesPos().stream());
    }
}
