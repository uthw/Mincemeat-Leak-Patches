package dev.leakpatches.mixin;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code SlabfishBucketModel$Overrides} keeps the entire baked model map (ModernFix's
 * {@code EmulatedModelRegistry}) just to look up the small set of keys in {@code modelLocations}.
 */
@Pseudo
@Mixin(targets = "com.teamabnormals.environmental.client.model.SlabfishBucketModel$Overrides", remap = false)
public abstract class EnvironmentalSlabfishBucketOverridesMixin {
    @Mutable
    @Shadow
    @Final
    private Map<ResourceLocation, BakedModel> modelManager;

    @Shadow
    @Final
    private Map<ResourceLocation, ResourceLocation> modelLocations;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void leakpatches$shrinkModelMap(CallbackInfo ci) {
        if (this.modelManager == null || this.modelLocations == null) return;
        Map<ResourceLocation, BakedModel> subset = new HashMap<>(Math.max(4, this.modelLocations.size() * 2));
        for (ResourceLocation loc : this.modelLocations.values()) {
            BakedModel baked = this.modelManager.get(loc);
            if (baked != null) {
                subset.put(loc, baked);
            }
        }
        this.modelManager = subset;
    }
}
