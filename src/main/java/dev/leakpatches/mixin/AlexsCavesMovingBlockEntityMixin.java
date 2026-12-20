package dev.leakpatches.mixin;

import dev.leakpatches.AlexsCavesPatch;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.item.AbstractMovingBlockEntity", remap = false)
public abstract class AlexsCavesMovingBlockEntityMixin extends Entity {
    @Unique
    private boolean leakpatches$movingBlockCounted;

    protected AlexsCavesMovingBlockEntityMixin() {
        super(null, null);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!this.leakpatches$movingBlockCounted) {
            this.leakpatches$movingBlockCounted = true;
            AlexsCavesPatch.movingBlockAdded();
        }
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (this.leakpatches$movingBlockCounted) {
            this.leakpatches$movingBlockCounted = false;
            AlexsCavesPatch.movingBlockRemoved();
        }
    }

    @Inject(method = "m_8119_", at = @At("HEAD"), remap = false)
    private void leakpatches$ensureCounted(CallbackInfo ci) {
        if (!this.leakpatches$movingBlockCounted && !this.isRemoved()) {
            this.leakpatches$movingBlockCounted = true;
            AlexsCavesPatch.movingBlockAdded();
        }
    }
}
