package dev.leakpatches.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes two Alex's Mobs {@code EntityGazelle} fleeing bugs without changing the base panic
 * duration ({@code 100 + random.nextInt(150)} ticks):
 *
 * <ol>
 *   <li><b>Phantom sprint particles while stopped:</b> {@code EntityGazelle} keeps
 *       {@code isSprinting() == true} for the entire {@code revengeCooldown}, and vanilla
 *       {@code Entity.canSpawnSprintParticle()} ({@code m_5843_}) has no velocity check. Record
 *       actual horizontal displacement per tick and suppress sprint particles when stationary.
 *   <li><b>Spinning in place around waypoints:</b> Panic sets {@code MOVEMENT_SPEED} base to
 *       {@code 0.475F}; compounded with the vanilla {@code +30%} sprint modifier and
 *       {@code AnimalAIHerdPanic}'s {@code 1.1x} multiplier, steady-state speed reaches
 *       {@code ~0.996} blocks/tick ({@code 0.98 * s^2 / 0.454}), exceeding the gazelle's entire
 *       {@code 0.85}-block waypoint acceptance box ({@code width / 2 = 0.425}). Lowering the panic
 *       base speed to {@code 0.38} yields {@code ~0.64} blocks/tick ({@code ~4.7x} wander speed),
 *       staying safely under the waypoint box width.
 * </ol>
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityGazelle", remap = false)
public abstract class AlexsMobsGazelleMixin extends Animal {
    @Unique
    private static final double LEAKPATCHES_PANIC_BASE_SPEED = 0.38D;

    @Unique
    private static final double LEAKPATCHES_MIN_MOVE_SQ = 1.0E-4D;

    @Unique
    private double leakpatches$prevX;

    @Unique
    private double leakpatches$prevZ;

    @Unique
    private double leakpatches$lastHorizDistSq;

    @Unique
    private boolean leakpatches$hasPrevPos;

    protected AlexsMobsGazelleMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @ModifyConstant(
            method = "m_8119_",
            constant = @Constant(doubleValue = 0.4749999940395355D)
    )
    private double leakpatches$capPanicBaseSpeed(double original) {
        return LEAKPATCHES_PANIC_BASE_SPEED;
    }

    @Inject(method = "m_8119_", at = @At("TAIL"))
    private void leakpatches$trackHorizontalMovement(CallbackInfo ci) {
        double x = this.getX();
        double z = this.getZ();
        if (this.leakpatches$hasPrevPos) {
            double dx = x - this.leakpatches$prevX;
            double dz = z - this.leakpatches$prevZ;
            this.leakpatches$lastHorizDistSq = dx * dx + dz * dz;
        }
        this.leakpatches$prevX = x;
        this.leakpatches$prevZ = z;
        this.leakpatches$hasPrevPos = true;
    }

    // Overrides Entity.m_5843_() (canSpawnSprintParticle) in production SRG.
    public boolean m_5843_() {
        return super.canSpawnSprintParticle()
                && this.leakpatches$hasPrevPos
                && this.leakpatches$lastHorizDistSq > LEAKPATCHES_MIN_MOVE_SQ;
    }
}
