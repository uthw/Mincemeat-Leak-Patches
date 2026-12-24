package dev.leakpatches.mixin;

import dev.leakpatches.EmberlensPatch;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pre-indexes *_n.png/*_s.png resources to avoid thousands of failing getResource() lookups. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.texture.pbr.loader.AtlasPBRLoader", remap = false)
public abstract class IrisAtlasPBRLoaderMixin {
    @Inject(
            method = "load(Lnet/minecraft/client/renderer/texture/TextureAtlas;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/irisshaders/iris/texture/pbr/loader/PBRTextureLoader$PBRTextureConsumer;)V",
            at = @At("HEAD"),
            remap = false)
    private void leakpatches$beginPbrIndex(
            TextureAtlas atlas, ResourceManager resourceManager, @Coerce Object consumer, CallbackInfo ci) {
        EmberlensPatch.beginAtlasPbrLoad(resourceManager);
    }

    @Inject(
            method = "load(Lnet/minecraft/client/renderer/texture/TextureAtlas;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/irisshaders/iris/texture/pbr/loader/PBRTextureLoader$PBRTextureConsumer;)V",
            at = @At("RETURN"),
            remap = false)
    private void leakpatches$endPbrIndex(
            TextureAtlas atlas, ResourceManager resourceManager, @Coerce Object consumer, CallbackInfo ci) {
        EmberlensPatch.endAtlasPbrLoad();
    }

    @Inject(
            method = "createPBRSprite",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void leakpatches$skipMissingPbrSprite(
            TextureAtlasSprite sprite,
            ResourceManager resourceManager,
            TextureAtlas atlas,
            int atlasWidth,
            int atlasHeight,
            int mipLevel,
            @Coerce Object pbrType,
            CallbackInfoReturnable<Object> cir) {
        if (sprite != null && EmberlensPatch.isPbrResourceDefinitelyMissing(sprite.contents().name(), pbrType)) {
            cir.setReturnValue(null);
        }
    }
}
