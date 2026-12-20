package dev.leakpatches.mixin;

import com.mojang.datafixers.util.Pair;
import dev.leakpatches.BlueprintBiomeSliceHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blueprint's {@code ModdedBiomeSource.getSlice} allocates and copies {@code Pair[] slices} on every
 * single biome query so rejected slices can be nulled out. Replace the array clone with a bitmask
 * over pre-extracted slice arrays (falling back to stock Blueprint if there are more than 64 slices).
 */
@Pseudo
@Mixin(targets = "com.teamabnormals.blueprint.common.world.modification.ModdedBiomeSource", remap = false)
public abstract class BlueprintModdedBiomeSourceMixin {
    @Shadow(remap = false)
    @Final
    private Registry<Biome> biomes;

    @Shadow(remap = false)
    @Final
    private BiomeSource originalSource;

    @Shadow(remap = false)
    @Final
    private Pair<ResourceLocation, ?>[] slices;

    @Shadow(remap = false)
    @Final
    private int totalWeight;

    @Shadow(remap = false)
    @Final
    private Biome originalSourceMarker;

    @Shadow(remap = false)
    private long getPositionalRandom(int x, int z) {
        throw new AssertionError();
    }

    @Unique
    private ResourceLocation[] leakpatches$sliceNames;

    @Unique
    private int[] leakpatches$sliceWeights;

    @Unique
    private Object[] leakpatches$sliceProviders;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void leakpatches$cacheSlices(CallbackInfo ci) {
        if (!BlueprintBiomeSliceHelper.AVAILABLE || this.slices == null || this.slices.length > 64) {
            return;
        }
        int len = this.slices.length;
        ResourceLocation[] names = new ResourceLocation[len];
        int[] weights = new int[len];
        Object[] providers = new Object[len];
        for (int i = 0; i < len; i++) {
            Pair<ResourceLocation, ?> pair = this.slices[i];
            if (pair == null) {
                return;
            }
            names[i] = pair.getFirst();
            Object slice = pair.getSecond();
            weights[i] = BlueprintBiomeSliceHelper.sliceWeight(slice);
            providers[i] = BlueprintBiomeSliceHelper.sliceProvider(slice);
        }
        this.leakpatches$sliceNames = names;
        this.leakpatches$sliceWeights = weights;
        this.leakpatches$sliceProviders = providers;
    }

    @Inject(
            method = "getSlice(IIILnet/minecraft/world/level/biome/Climate$Sampler;Z)Ljava/lang/Object;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void leakpatches$fastGetSlice(
            int x,
            int y,
            int z,
            Climate.Sampler sampler,
            boolean returnBiome,
            CallbackInfoReturnable<Object> cir
    ) {
        int[] weights = this.leakpatches$sliceWeights;
        if (weights == null) {
            return;
        }
        int remainingWeight = this.totalWeight;
        if (remainingWeight <= 0) {
            cir.setReturnValue(returnBiome ? this.originalSource.getNoiseBiome(x, y, z, sampler) : null);
            return;
        }
        Object[] providers = this.leakpatches$sliceProviders;
        ResourceLocation[] names = this.leakpatches$sliceNames;
        long rand = this.getPositionalRandom(x, z);
        int roll = Math.floorMod(rand, remainingWeight);
        long excludedMask = 0L;
        for (int i = 0; i < weights.length; i++) {
            if ((excludedMask & (1L << i)) != 0L) {
                continue;
            }
            if ((roll -= weights[i]) < 0) {
                Holder<Biome> holder = BlueprintBiomeSliceHelper.getNoiseBiome(
                        providers[i], x, y, z, sampler, this.originalSource, this.biomes);
                if (holder.value() == this.originalSourceMarker) {
                    excludedMask |= (1L << i);
                    remainingWeight -= weights[i];
                    if (remainingWeight <= 0) {
                        break;
                    }
                    roll = Math.floorMod(rand, remainingWeight);
                    i = -1;
                    continue;
                }
                cir.setReturnValue(returnBiome ? holder : names[i]);
                return;
            }
        }
        cir.setReturnValue(returnBiome ? this.originalSource.getNoiseBiome(x, y, z, sampler) : null);
    }
}
