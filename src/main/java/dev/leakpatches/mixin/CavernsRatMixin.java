package dev.leakpatches.mixin;

import dev.leakpatches.CavernsRatHelper;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * In Caverns and Chasms, rats scan for nearby pack members and run a stream/sort/limit(4)/collect
 * every single tick. Throttle the scan to once per second per rat (staggered by entity ID), pick
 * the closest 4 in a single zero-stream O(n) pass, and strip the trailing stream pipeline in
 * {@code LeakPatchesMixinPlugin.postApply}.
 */
@Pseudo
@Mixin(targets = "com.teamabnormals.caverns_and_chasms.common.entity.animal.rat.Rat", remap = false)
public abstract class CavernsRatMixin {
    @Shadow(remap = false)
    private List<?> pack;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(
            method = "m_8107_", // Rat.aiStep
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    // Level.getEntitiesOfClass
                    target = "Lnet/minecraft/world/level/Level;m_6443_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            )
    )
    private <T extends Entity> List<T> leakpatches$throttlePackScan(Level level, Class<T> type, AABB box, Predicate<? super T> filter) {
        return CavernsRatHelper.selectClosestPack((Entity) (Object) this, level, type, box, filter, (List) this.pack);
    }
}
