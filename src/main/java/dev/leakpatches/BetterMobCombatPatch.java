package dev.leakpatches;

import net.minecraft.world.entity.Entity;

/**
 * Caches Geckolib's {@code instanceof GeoAnimatable} check per entity class so Better Mob Combat
 * stops triggering HotSpot secondary-super-cache misses across hundreds of mob subclasses on every
 * {@code Mob.getItemBySlot}, {@code Mob.tick}, and {@code Enchantment.getSlotItems} call.
 */
public final class BetterMobCombatPatch {
    private static final Class<?> GEO_ANIMATABLE = loadGeoAnimatable();
    private static final ClassValue<Boolean> GEO_CACHE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return GEO_ANIMATABLE != null && GEO_ANIMATABLE.isAssignableFrom(type);
        }
    };

    private BetterMobCombatPatch() {}

    private static Class<?> loadGeoAnimatable() {
        try {
            return Class.forName(
                    "software.bernie.geckolib.core.animatable.GeoAnimatable",
                    false,
                    BetterMobCombatPatch.class.getClassLoader());
        } catch (ClassNotFoundException ignored) {
            return null;
        }
    }

    public static boolean isGeoAnimatable(Entity entity) {
        return entity != null && GEO_ANIMATABLE != null && GEO_CACHE.get(entity.getClass());
    }
}
