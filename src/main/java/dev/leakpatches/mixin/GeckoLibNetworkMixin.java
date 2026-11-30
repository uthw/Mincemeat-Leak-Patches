package dev.leakpatches.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * This registry is for singletons (items, armor). Block Factory's Bosses registers every boss entity and some block
 * entities in it. Those animate through GeckoLib's entity/block-entity packets, so the registration is never read.
 */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.network.GeckoLibNetwork", remap = false)
public abstract class GeckoLibNetworkMixin {
    @Inject(method = "registerSyncedAnimatable", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$skipInstances(@Coerce Object animatable, CallbackInfo ci) {
        if (animatable instanceof Entity || animatable instanceof BlockEntity) ci.cancel();
    }
}
