package dev.leakpatches.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Anchor mixin (priority 2000) so {@link dev.leakpatches.LeakPatchesMixinPlugin#postApply} can guard
 * Cold Sweat's {@code MixinBlockUpdate$Server.onBlockUpdate} injection after it merges into
 * {@link ServerLevel}.
 */
@Mixin(value = ServerLevel.class, priority = 2000, remap = false)
public abstract class ServerLevelColdSweatMixin {}
