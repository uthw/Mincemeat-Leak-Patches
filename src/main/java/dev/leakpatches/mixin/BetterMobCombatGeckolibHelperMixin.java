package dev.leakpatches.mixin;

import dev.leakpatches.BetterMobCombatPatch;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.Thelnfamous1.bettermobcombat.compatibility.GeckolibHelper", remap = false)
public abstract class BetterMobCombatGeckolibHelperMixin {
    @Inject(method = "isGeoAnimatable", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$cachedIsGeoAnimatable(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(BetterMobCombatPatch.isGeoAnimatable(entity));
    }
}
