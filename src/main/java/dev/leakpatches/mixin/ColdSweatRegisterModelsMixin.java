package dev.leakpatches.mixin;

import java.util.Collections;
import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cold Sweat's {@code RegisterModels.overrideModels} stores {@code event.getModels()} in a static field
 * and only uses it during that same call, pinning ModernFix's {@code EmulatedModelRegistry} (and its
 * {@code InsertionOrderedLinkedSet} + model locations) for the lifetime of the client.
 */
@Pseudo
@Mixin(targets = "com.momosoftworks.coldsweat.client.event.RegisterModels", remap = false)
public abstract class ColdSweatRegisterModelsMixin {
    @Shadow
    private static Map<ResourceLocation, BakedModel> BAKED_MODELS;

    @Inject(method = "overrideModels", at = @At("RETURN"), remap = false)
    private static void leakpatches$releaseBakedModels(CallbackInfo ci) {
        BAKED_MODELS = Collections.emptyMap();
    }
}
