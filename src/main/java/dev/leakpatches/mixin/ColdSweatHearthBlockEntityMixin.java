package dev.leakpatches.mixin;

import dev.leakpatches.ColdSweatPatch;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks active server-side {@code HearthBlockEntity} instances so {@link ColdSweatPatch} can skip
 * Cold Sweat's per-block-update {@code BlockStateChangedEvent} scheduling when no loaded hearth is
 * near the changed block.
 */
@Pseudo
@Mixin(targets = "com.momosoftworks.coldsweat.common.blockentity.HearthBlockEntity", remap = false)
public abstract class ColdSweatHearthBlockEntityMixin {
    @Unique
    private boolean leakpatches$hearthTracked;

    @Inject(method = "init()V", at = @At("HEAD"), remap = false)
    private void leakpatches$trackOnInit(CallbackInfo ci) {
        if (!this.leakpatches$hearthTracked && ColdSweatPatch.trackHearth(this)) {
            this.leakpatches$hearthTracked = true;
        }
    }

    @Inject(method = "tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), remap = false)
    private void leakpatches$trackOnTick(Level level, BlockPos pos, CallbackInfo ci) {
        if (!this.leakpatches$hearthTracked && !level.isClientSide && ColdSweatPatch.trackHearth(this)) {
            this.leakpatches$hearthTracked = true;
        }
    }

    @Inject(method = "m_7651_()V", at = @At("HEAD"), remap = false)
    private void leakpatches$untrackOnRemoved(CallbackInfo ci) {
        if (this.leakpatches$hearthTracked) {
            this.leakpatches$hearthTracked = false;
            ColdSweatPatch.untrackHearth(this);
        }
    }

    @Inject(method = "cleanup()V", at = @At("HEAD"), remap = false)
    private void leakpatches$untrackOnCleanup(CallbackInfo ci) {
        if (this.leakpatches$hearthTracked) {
            this.leakpatches$hearthTracked = false;
            ColdSweatPatch.untrackHearth(this);
        }
    }
}
