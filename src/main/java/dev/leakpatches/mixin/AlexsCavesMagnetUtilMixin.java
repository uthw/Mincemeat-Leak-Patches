package dev.leakpatches.mixin;

import dev.leakpatches.AlexsCavesPatch;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil", remap = false)
public abstract class AlexsCavesMagnetUtilMixin {
    @Inject(method = "getMovingBlockCollisions", at = @At("HEAD"), cancellable = true, remap = false)
    private static void leakpatches$skipWhenNoMovingBlocks(
            Entity entity, AABB aabb, CallbackInfoReturnable<List<VoxelShape>> cir) {
        if (!AlexsCavesPatch.hasActiveMovingBlocks()) {
            cir.setReturnValue(List.of());
        }
    }
}
