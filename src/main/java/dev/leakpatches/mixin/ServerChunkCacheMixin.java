package dev.leakpatches.mixin;

import com.mojang.datafixers.util.Either;
import dev.leakpatches.LeakPatches;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * When a chunk fails worldgen (e.g. under SuperChunk/C2ME), its future resolves to
 * {@code Either.right(UNLOADED)}. A creating {@code getChunk(..., FULL, true)} call (such as from
 * player movement / fluid collision) then throws {@code IllegalStateException: Chunk not there when
 * requested: UNLOADED}, crashing/kicking the player with "Ticking player". Return an
 * {@link EmptyLevelChunk} instead so the server thread stays alive.
 */
@Mixin(value = ServerChunkCache.class, remap = false)
public abstract class ServerChunkCacheMixin {
    /**
     * Redirects {@code CompletableFuture.join()} in {@code ServerChunkCache.getChunk(int, int, ChunkStatus, boolean)}.
     * Note that {@code getChunk} has two {@code join()} calls: the off-thread {@code supplyAsync} path returns a
     * {@link ChunkAccess} directly, while the main-thread chunk-future path returns an {@link Either}. Only handle
     * {@link Either} results so off-thread worldgen callers (e.g. GA2) do not hit a {@link ClassCastException}.
     */
    @SuppressWarnings("unchecked")
    @Redirect(
            method = "m_7587_(IILnet/minecraft/world/level/chunk/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/concurrent/CompletableFuture;join()Ljava/lang/Object;",
                    remap = false
            ),
            remap = false
    )
    private Object leakpatches$fallbackOnUnloadedCreate(
            CompletableFuture<?> future,
            int x,
            int z,
            ChunkStatus leastStatus,
            boolean create
    ) {
        Object raw = future.join();
        if (!(raw instanceof Either<?, ?> either)) {
            return raw;
        }
        Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure> result =
                (Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>) either;
        if (create && leastStatus == ChunkStatus.FULL && result.right().isPresent()) {
            Level level = ((ServerChunkCache) (Object) this).getLevel();
            LeakPatches.LOGGER.error(
                    "Returning EmptyLevelChunk for failed/unloaded chunk [{}, {}] in {} (failure={})",
                    x, z, level.dimension().location(), result.right().get()
            );
            return Either.left(new EmptyLevelChunk(level, new ChunkPos(x, z), level.getUncachedNoiseBiome(0, 0, 0)));
        }
        return result;
    }
}
