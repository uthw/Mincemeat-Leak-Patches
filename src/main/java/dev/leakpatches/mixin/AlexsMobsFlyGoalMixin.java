package dev.leakpatches.mixin;

import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * In Alex's Mobs, {@code EntityFly$AnnoyZombieGoal} scans for nearby {@code Entity.class} on the
 * exact same global tick ({@code gameTime % 10 == 0}) for every fly in the world. Stagger scans per
 * fly ID (every 20 ticks).
 *
 * <p>Note: {@code Collections.sort} in this method is intentionally left alone because
 * {@code alex-mobs-tweaks-omni} ({@code NearestCandidateCollectionsForgeMixin}) already redirects it
 * with {@code defaultRequire = 1}.
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityFly$AnnoyZombieGoal", remap = false)
public abstract class AlexsMobsFlyGoalMixin {
    @Unique
    private static volatile Field leakpatches$flyOuterField;

    @Unique
    private Entity leakpatches$getFly() {
        try {
            Field f = leakpatches$flyOuterField;
            if (f == null) {
                f = this.getClass().getDeclaredField("this$0");
                f.setAccessible(true);
                leakpatches$flyOuterField = f;
            }
            return (Entity) f.get(this);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Redirect(
            method = "m_8036_",
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    target = "Lnet/minecraft/world/level/Level;m_46467_()J"
            )
    )
    private long leakpatches$staggerScanTick(Level level) {
        Entity self = this.leakpatches$getFly();
        if (self == null) {
            return level.getGameTime();
        }
        long t = level.getGameTime() + self.getId();
        return (t % 20L == 0L) ? 0L : 1L;
    }
}
