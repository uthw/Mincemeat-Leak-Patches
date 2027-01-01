package dev.leakpatches.mixin;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In Alex's Mobs, {@code AnimalAIHerdPanic.start()} ({@code m_8056_}) discards the boolean return
 * value of {@code PathNavigation.moveTo()} ({@code m_26519_}) and unconditionally sets
 * {@code this.running = true}. Capture the result and reflect whether navigation actually started.
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.ai.AnimalAIHerdPanic", remap = false)
public abstract class AlexsMobsHerdPanicMixin {
    @Shadow(remap = false)
    protected boolean running;

    @Unique
    private boolean leakpatches$moveStarted;

    @Redirect(
            method = "m_8056_",
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;m_26519_(DDDD)Z"
            )
    )
    private boolean leakpatches$captureMoveTo(PathNavigation nav, double x, double y, double z, double speed) {
        boolean started = nav.moveTo(x, y, z, speed);
        this.leakpatches$moveStarted = started;
        return started;
    }

    @Inject(method = "m_8056_", at = @At("TAIL"))
    private void leakpatches$syncRunning(CallbackInfo ci) {
        this.running = this.leakpatches$moveStarted;
    }
}
