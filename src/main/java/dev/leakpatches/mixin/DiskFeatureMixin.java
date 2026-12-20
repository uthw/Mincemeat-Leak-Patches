package dev.leakpatches.mixin;

import com.mojang.serialization.Codec;
import dev.leakpatches.DiskFeatureOptimizer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.DiskFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces vanilla {@code DiskFeature.placeColumn} ({@code m_224995_}) with a zero-allocation
 * column-cached evaluator via {@link DiskFeatureOptimizer}.
 */
@Mixin(value = DiskFeature.class, remap = false)
public abstract class DiskFeatureMixin extends Feature<DiskConfiguration>
        implements DiskFeatureOptimizer.FeatureAccessor {
    protected DiskFeatureMixin(Codec<DiskConfiguration> codec) {
        super(codec);
    }

    @Unique
    @Override
    public void leakpatches$markAbove(WorldGenLevel level, BlockPos pos) {
        this.markAboveForPostProcessing(level, pos);
    }

    @Inject(
            method = "m_224995_(Lnet/minecraft/world/level/levelgen/feature/configurations/DiskConfiguration;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;IILnet/minecraft/core/BlockPos$MutableBlockPos;)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void leakpatches$fastPlaceColumn(
            DiskConfiguration config,
            WorldGenLevel level,
            RandomSource random,
            int maxY,
            int minY,
            BlockPos.MutableBlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(DiskFeatureOptimizer.placeColumn(
                config, level, random, maxY, minY, pos, this));
    }
}
