package dev.leakpatches.mixin;

import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Anchor mixin (priority 2000) so {@link dev.leakpatches.LeakPatchesMixinPlugin} can register a
 * post-MixinExtras {@code IExtension} that short-circuits AsyncParticles' {@code @WrapMethod}
 * wrappers on {@link LevelChunkSection} when running outside particle threads (avoiding 3x
 * {@code Integer.valueOf} + {@code Object[3]} boxing on every worldgen/server block lookup).
 */
@Mixin(value = LevelChunkSection.class, priority = 2000, remap = false)
public abstract class LevelChunkSectionAsyncParticlesMixin {}
